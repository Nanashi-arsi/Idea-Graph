package com.example.ideagraph.shared

import com.example.ideagraph.shared.domain.model.Idea
import com.example.ideagraph.shared.domain.model.IdeaLink
import com.example.ideagraph.shared.domain.model.Tag
import com.example.ideagraph.shared.domain.repository.IdeaRepository
import com.example.ideagraph.shared.domain.repository.LinkRepository
import com.example.ideagraph.shared.domain.repository.TagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class InMemoryStore {
    val ideas = MutableStateFlow<Map<String, Idea>>(emptyMap())
    val links = MutableStateFlow<Map<String, IdeaLink>>(emptyMap())
    val tags = MutableStateFlow<Map<String, Tag>>(emptyMap())
    val ideaTags = MutableStateFlow<Set<Pair<String, String>>>(emptySet())

    val ideaRepository = object : IdeaRepository {
        override suspend fun create(idea: Idea) {
            require(idea.id !in ideas.value)
            save(idea)
        }
        override suspend fun update(idea: Idea) {
            require(idea.id in ideas.value)
            save(idea)
        }
        private fun save(idea: Idea) {
            val ids = idea.tags.map { name ->
                tags.value.values.firstOrNull { it.name == name }?.id
                    ?: error("Tag must exist: $name")
            }
            ideas.value = ideas.value + (idea.id to idea)
            ideaTags.value = ideaTags.value.filterNot { it.first == idea.id }.toSet() + ids.map { idea.id to it }
        }
        override suspend fun delete(id: String) {
            ideas.value = ideas.value - id
            links.value = links.value.filterValues { it.fromIdeaId != id && it.toIdeaId != id }
            ideaTags.value = ideaTags.value.filterNot { it.first == id }.toSet()
        }
        override suspend fun get(id: String): Idea? = ideas.value[id]
        override fun list(): Flow<List<Idea>> = ideas.map { it.values.toList() }
        override fun search(query: String): Flow<List<Idea>> = list().map { all ->
            all.filter { idea ->
                idea.title.contains(query, ignoreCase = true) || idea.body.contains(query, ignoreCase = true) ||
                    idea.tags.any { it.contains(query, ignoreCase = true) }
            }
        }
        override fun allTags(): Flow<List<Tag>> = tags.map { it.values.toList() }
    }
    val linkRepository = object : LinkRepository {
        override suspend fun create(link: IdeaLink) {
            require(link.id !in links.value && link.fromIdeaId in ideas.value && link.toIdeaId in ideas.value)
            links.value = links.value + (link.id to link)
        }
        override suspend fun delete(id: String) { links.value = links.value - id }
        override fun listForIdea(ideaId: String): Flow<List<IdeaLink>> = listAll().map { links ->
            links.filter { it.fromIdeaId == ideaId || it.toIdeaId == ideaId }
        }
        override fun listAll(): Flow<List<IdeaLink>> = links.map { it.values.toList() }
    }
    val tagRepository = object : TagRepository {
        override suspend fun create(tag: Tag) {
            require(tag.id !in tags.value && tags.value.values.none { it.name == tag.name })
            tags.value = tags.value + (tag.id to tag)
        }
        override suspend fun delete(id: String) {
            val name = tags.value[id]?.name
            tags.value = tags.value - id
            ideaTags.value = ideaTags.value.filterNot { it.second == id }.toSet()
            if (name != null) ideas.value = ideas.value.mapValues { (_, idea) ->
                idea.copy(tags = idea.tags.filterNot { it == name })
            }
        }
        override fun list(): Flow<List<Tag>> = tags.map { it.values.toList() }
        override suspend fun findByName(name: String): Tag? = tags.value.values.firstOrNull { it.name == name }
    }
}
