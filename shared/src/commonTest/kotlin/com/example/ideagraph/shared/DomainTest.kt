package com.example.ideagraph.shared

import com.example.ideagraph.shared.domain.model.Idea
import com.example.ideagraph.shared.domain.model.IdeaLink
import com.example.ideagraph.shared.domain.model.Tag
import com.example.ideagraph.shared.domain.usecase.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DomainTest {
    private val time = Instant.parse("2025-01-01T00:00:00Z")
    private fun idea(id: String, title: String = id, body: String = "", tags: List<String> = emptyList()) =
        Idea(id, title, body, tags, time, time)
    private fun link(id: String, from: String, to: String) = IdeaLink(id, from, to, null, time)

    @Test
    fun ideaCrudAndUseCases() = runTest {
        val store = InMemoryStore()
        val repo = store.ideaRepository
        val original = idea("one")
        AddIdeaUseCase(repo)(original)
        assertEquals(original, GetIdeaUseCase(repo)("one"))
        UpdateIdeaUseCase(repo)(original.copy(title = "Changed"))
        assertEquals("Changed", GetIdeaUseCase(repo)("one")?.title)
        assertEquals(1, ListIdeasUseCase(repo)().first().size)
        DeleteIdeaUseCase(repo)("one")
        assertNull(GetIdeaUseCase(repo)("one"))
        assertTrue(ListIdeasUseCase(repo)().first().isEmpty())
    }

    @Test
    fun linksCrudAndDirection() = runTest {
        val store = InMemoryStore()
        store.ideaRepository.create(idea("a")); store.ideaRepository.create(idea("b"))
        val item = link("l", "a", "b")
        LinkIdeasUseCase(store.linkRepository)(item)
        assertEquals(listOf(item), store.linkRepository.listForIdea("b").first())
        assertEquals(listOf(item), store.linkRepository.listAll().first())
        UnlinkIdeasUseCase(store.linkRepository)("l")
        assertTrue(store.linkRepository.listAll().first().isEmpty())
    }

    @Test
    fun tagsCrud() = runTest {
        val store = InMemoryStore()
        val tag = Tag("t", "android")
        store.tagRepository.create(tag)
        assertEquals(tag, store.tagRepository.findByName("android"))
        assertEquals(listOf(tag), store.tagRepository.list().first())
        assertEquals(listOf(tag), store.ideaRepository.allTags().first())
        store.tagRepository.delete("t")
        assertNull(store.tagRepository.findByName("android"))
        assertTrue(store.tagRepository.list().first().isEmpty())
    }

    @Test
    fun searchTextAndTag() = runTest {
        val store = InMemoryStore()
        store.tagRepository.create(Tag("t", "android"))
        store.ideaRepository.create(idea("a", "Compose", "Mobile UI", listOf("android")))
        store.ideaRepository.create(idea("b", "Other"))
        val search = SearchIdeasUseCase(store.ideaRepository)
        assertEquals(listOf("a"), search("MOBILE").first().map { it.id })
        assertEquals(listOf("a"), search("droid").first().map { it.id })
        assertTrue(search("missing").first().isEmpty())
    }

    @Test
    fun deletingIdeaCascadesLinksAndAssociations() = runTest {
        val store = InMemoryStore()
        store.tagRepository.create(Tag("t", "ui"))
        store.ideaRepository.create(idea("a", tags = listOf("ui")))
        store.ideaRepository.create(idea("b", tags = listOf("ui")))
        store.linkRepository.create(link("ab", "a", "b"))
        store.linkRepository.create(link("ba", "b", "a"))
        store.ideaRepository.delete("a")
        assertTrue(store.linkRepository.listAll().first().isEmpty())
        assertEquals(setOf("b" to "t"), store.ideaTags.value)
        assertEquals(listOf(Tag("t", "ui")), store.tagRepository.list().first())
    }

    @Test
    fun deletingTagCascadesAssociations() = runTest {
        val store = InMemoryStore()
        store.tagRepository.create(Tag("t", "ui"))
        store.ideaRepository.create(idea("a", tags = listOf("ui")))
        store.tagRepository.delete("t")
        assertTrue(store.ideaTags.value.isEmpty())
        assertTrue(store.ideaRepository.get("a")!!.tags.isEmpty())
    }

    @Test
    fun suggestionsScoreTagsKeywordsAndReasons() = runTest {
        val store = InMemoryStore()
        store.tagRepository.create(Tag("t1", "ui")); store.tagRepository.create(Tag("t2", "android"))
        store.ideaRepository.create(idea("source", "Compose design", "Build a screen", listOf("ui", "android")))
        store.ideaRepository.create(idea("target", "COMPOSE screen", "design design", listOf("android", "ui")))
        val result = SuggestLinksUseCase(store.ideaRepository, store.linkRepository)("source").single()
        assertEquals(9, result.score)
        assertEquals("source", result.sourceIdeaId)
        assertEquals("target", result.targetIdeaId)
        assertEquals("2 shared tags: android, ui; 3 shared keywords: compose, design, screen", result.reason)
    }

    @Test
    fun suggestionsExcludeLinksBothWaysAndSource() = runTest {
        val store = InMemoryStore()
        for (id in listOf("source", "out", "in", "free")) store.ideaRepository.create(idea(id, "common"))
        store.linkRepository.create(link("l1", "source", "out"))
        store.linkRepository.create(link("l2", "in", "source"))
        assertEquals(listOf("free"), SuggestLinksUseCase(store.ideaRepository, store.linkRepository)("source").map { it.targetIdeaId })
    }

    @Test
    fun suggestionsOrderLimitAndIgnoreShortWords() = runTest {
        val store = InMemoryStore()
        store.tagRepository.create(Tag("t", "ui"))
        store.ideaRepository.create(idea("source", "an big word", tags = listOf("ui")))
        store.ideaRepository.create(idea("low", "big an"))
        store.ideaRepository.create(idea("high", "word", tags = listOf("ui")))
        store.ideaRepository.create(idea("none", "an"))
        val suggest = SuggestLinksUseCase(store.ideaRepository, store.linkRepository)
        assertEquals(listOf("high", "low"), suggest("source").map { it.targetIdeaId })
        assertEquals(listOf("high"), suggest("source", 1).map { it.targetIdeaId })
        assertTrue(suggest("source", 0).isEmpty())
        assertTrue(suggest("missing").isEmpty())
        assertFalse(suggest("source").any { it.targetIdeaId == "none" })
    }
}
