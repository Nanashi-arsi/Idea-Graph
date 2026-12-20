@file:OptIn(kotlin.time.ExperimentalTime::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.ideagraph.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ideagraph.shared.domain.model.Idea
import com.example.ideagraph.shared.domain.model.IdeaLink
import com.example.ideagraph.shared.domain.model.IdeaSuggestion
import com.example.ideagraph.shared.domain.repository.IdeaRepository
import com.example.ideagraph.shared.domain.repository.LinkRepository
import com.example.ideagraph.shared.domain.usecase.AddIdeaUseCase
import com.example.ideagraph.shared.domain.usecase.DeleteIdeaUseCase
import com.example.ideagraph.shared.domain.usecase.GetIdeaUseCase
import com.example.ideagraph.shared.domain.usecase.LinkIdeasUseCase
import com.example.ideagraph.shared.domain.usecase.SearchIdeasUseCase
import com.example.ideagraph.shared.domain.usecase.SuggestLinksUseCase
import com.example.ideagraph.shared.domain.usecase.UnlinkIdeasUseCase
import com.example.ideagraph.shared.domain.usecase.UpdateIdeaUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import java.util.UUID

class IdeasViewModel(
    search: SearchIdeasUseCase,
    repository: IdeaRepository,
) : ViewModel() {
    val query = MutableStateFlow("")
    val selectedTag = MutableStateFlow<String?>(null)
    val tags = repository.allTags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val ideas = combine(query.flatMapLatest { search(it) }, selectedTag) { ideas, tag ->
        ideas.filter { tag == null || tag in it.tags }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

data class EditorState(
    val title: String = "",
    val body: String = "",
    val tags: String = "",
    val loading: Boolean = true,
    val saving: Boolean = false,
    val missing: Boolean = false,
    val error: Boolean = false,
    val titleError: Boolean = false,
)

class IdeaEditorViewModel(
    private val id: String,
    getIdea: GetIdeaUseCase,
    private val addIdea: AddIdeaUseCase,
    private val updateIdea: UpdateIdeaUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow(EditorState())
    val state = mutableState.asStateFlow()
    private var original: Idea? = null

    init {
        if (id == "new") {
            mutableState.update { it.copy(loading = false) }
        } else {
            viewModelScope.launch {
                try {
                    val idea = withContext(Dispatchers.IO) { getIdea(id) }
                    original = idea
                    mutableState.update {
                        if (idea == null) it.copy(loading = false, missing = true)
                        else it.copy(title = idea.title, body = idea.body, tags = idea.tags.joinToString(", "), loading = false)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    mutableState.update { it.copy(loading = false, error = true, missing = true) }
                }
            }
        }
    }

    fun setTitle(value: String) = mutableState.update { it.copy(title = value, titleError = false) }
    fun setBody(value: String) = mutableState.update { it.copy(body = value) }
    fun setTags(value: String) = mutableState.update { it.copy(tags = value) }

    fun save(onSaved: () -> Unit) {
        val current = state.value
        if (current.saving || current.loading || current.missing) return
        if (current.title.isBlank()) {
            mutableState.update { it.copy(titleError = true) }
            return
        }
        mutableState.update { it.copy(saving = true, error = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val now = Instant.fromEpochMilliseconds(System.currentTimeMillis())
                    val idea = Idea(
                        id = original?.id ?: UUID.randomUUID().toString(),
                        title = current.title.trim(),
                        body = current.body,
                        tags = current.tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                        createdAt = original?.createdAt ?: now,
                        updatedAt = now,
                    )
                    if (original == null) addIdea(idea) else updateIdea(idea)
                }
                onSaved()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(saving = false, error = true) }
            }
        }
    }
}

data class DetailState(
    val idea: Idea? = null,
    val ideas: List<Idea> = emptyList(),
    val links: List<IdeaLink> = emptyList(),
    val suggestions: List<IdeaSuggestion> = emptyList(),
    val suggested: Boolean = false,
    val busy: Boolean = false,
    val error: Boolean = false,
    val loading: Boolean = true,
)

class IdeaDetailViewModel(
    private val id: String,
    ideaRepository: IdeaRepository,
    linkRepository: LinkRepository,
    private val suggest: SuggestLinksUseCase,
    private val linkIdeas: LinkIdeasUseCase,
    private val unlinkIdeas: UnlinkIdeasUseCase,
    private val deleteIdea: DeleteIdeaUseCase,
) : ViewModel() {
    private val controls = MutableStateFlow(DetailState())
    val state = combine(ideaRepository.list(), linkRepository.listForIdea(id), controls) { ideas, links, control ->
        control.copy(idea = ideas.firstOrNull { it.id == id }, ideas = ideas, links = links, loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DetailState())

    fun suggestLinks() {
        if (controls.value.busy) return
        controls.update { it.copy(busy = true, error = false) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { suggest(id) }
                controls.update { it.copy(suggestions = result, suggested = true, busy = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                controls.update { it.copy(error = true, busy = false) }
            }
        }
    }

    fun link(targetId: String) {
        if (controls.value.busy) return
        controls.update { it.copy(busy = true, error = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    linkIdeas(IdeaLink(UUID.randomUUID().toString(), id, targetId, null, Instant.fromEpochMilliseconds(System.currentTimeMillis())))
                }
                controls.update { it.copy(suggestions = it.suggestions.filterNot { suggestion -> suggestion.targetIdeaId == targetId }, busy = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                controls.update { it.copy(error = true, busy = false) }
            }
        }
    }

    fun unlink(linkId: String) {
        if (controls.value.busy) return
        controls.update { it.copy(busy = true, error = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { unlinkIdeas(linkId) }
                controls.update { it.copy(busy = false, suggested = false, suggestions = emptyList()) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                controls.update { it.copy(error = true, busy = false) }
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (controls.value.busy) return
        controls.update { it.copy(busy = true, error = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { deleteIdea(id) }
                onDeleted()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                controls.update { it.copy(error = true, busy = false) }
            }
        }
    }
}

data class GraphState(val ideas: List<Idea> = emptyList(), val links: List<IdeaLink> = emptyList())

class GraphViewModel(ideas: IdeaRepository, links: LinkRepository) : ViewModel() {
    val state = combine(ideas.list(), links.listAll()) { ideasList, linksList ->
        GraphState(ideasList, linksList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GraphState())
}
