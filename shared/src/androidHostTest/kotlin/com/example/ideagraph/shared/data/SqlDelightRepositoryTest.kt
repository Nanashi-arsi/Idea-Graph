package com.example.ideagraph.shared.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.ideagraph.shared.db.IdeaGraphDatabase
import com.example.ideagraph.shared.domain.model.Idea
import com.example.ideagraph.shared.domain.model.IdeaLink
import com.example.ideagraph.shared.domain.model.Tag
import com.example.ideagraph.shared.domain.usecase.SuggestLinksUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlDelightRepositoryTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: IdeaGraphDatabase
    private lateinit var tx: IdeaGraphTransaction
    private lateinit var ideas: SqlDelightIdeaRepository
    private lateinit var links: SqlDelightLinkRepository
    private lateinit var tags: SqlDelightTagRepository
    private val time = Instant.parse("2025-01-01T00:00:00Z")

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        driver.execute(null, "PRAGMA foreign_keys = ON", 0)
        IdeaGraphDatabase.Schema.create(driver)
        db = IdeaGraphDatabaseFactory.createIdeaGraphDatabase(driver)
        tx = IdeaGraphTransaction(db)
        ideas = SqlDelightIdeaRepository(db, tx)
        links = SqlDelightLinkRepository(db, tx)
        tags = SqlDelightTagRepository(db, tx)
    }

    @AfterTest
    fun tearDown() = driver.close()

    private fun idea(id: String, title: String = id, body: String = "", tags: List<String> = emptyList()) =
        Idea(id, title, body, tags, time, time)
    private fun link(id: String, from: String, to: String) = IdeaLink(id, from, to, null, time)

    @Test
    fun ideaCrudAndTimestamps() = runTest {
        val original = idea("a", "Title", "Body", listOf("ui"))
        ideas.create(original)
        assertEquals(original, ideas.get("a"))
        val updated = original.copy(title = "Updated", tags = listOf("android"), updatedAt = Instant.parse("2025-02-01T00:00:00Z"))
        ideas.update(updated)
        assertEquals(updated, ideas.get("a"))
        assertEquals(listOf(updated), ideas.list().first())
        ideas.delete("a")
        assertNull(ideas.get("a"))
    }

    @Test
    fun tagCrudAndLookup() = runTest {
        val tag = Tag("id", "android")
        tags.create(tag)
        assertEquals(tag, tags.findByName("android"))
        assertEquals(listOf(tag), tags.list().first())
        assertEquals(listOf(tag), ideas.allTags().first())
        tags.delete(tag.id)
        assertNull(tags.findByName(tag.name))
        assertTrue(tags.list().first().isEmpty())
    }

    @Test
    fun linkCrudAndBothDirections() = runTest {
        ideas.create(idea("a")); ideas.create(idea("b"))
        val link = link("l", "a", "b")
        links.create(link)
        assertEquals(listOf(link), links.listForIdea("a").first())
        assertEquals(listOf(link), links.listForIdea("b").first())
        assertEquals(listOf(link), links.listAll().first())
        links.delete("l")
        assertTrue(links.listAll().first().isEmpty())
    }

    @Test
    fun tagReplacementAndSearch() = runTest {
        tags.create(Tag("existing", "ui"))
        ideas.create(idea("a", "Compose", "Mobile", listOf("ui", "android", "ui")))
        assertEquals(listOf("android", "ui"), ideas.get("a")!!.tags)
        assertEquals("existing", tags.findByName("ui")!!.id)
        assertEquals(listOf("a"), ideas.search("droid").first().map { it.id })
        assertEquals(listOf("a"), ideas.search("MOBILE").first().map { it.id })
        ideas.update(idea("a", "Compose", "Mobile", listOf("ui")))
        assertEquals(listOf("ui"), ideas.get("a")!!.tags)
        assertTrue(ideas.search("droid").first().isEmpty())
    }

    @Test
    fun cascadeDeleteAndForeignKeys() = runTest {
        ideas.create(idea("a", tags = listOf("ui")))
        ideas.create(idea("b", tags = listOf("ui")))
        links.create(link("ab", "a", "b")); links.create(link("ba", "b", "a"))
        db.ideaGraphQueries.deleteIdea("a")
        assertTrue(links.listAll().first().isEmpty())
        assertEquals(listOf("b"), db.ideaGraphQueries.listIdeaTags().executeAsList().map { it.idea_id })
        assertEquals(listOf("ui"), ideas.get("b")!!.tags)
        assertFailsWith<Exception> { db.ideaGraphQueries.addTagToIdea("missing", tags.findByName("ui")!!.id) }
    }

    @Test
    fun tagDeletionRemovesAssociations() = runTest {
        ideas.create(idea("a", tags = listOf("ui")))
        tags.delete(tags.findByName("ui")!!.id)
        assertTrue(db.ideaGraphQueries.listIdeaTags().executeAsList().isEmpty())
        assertTrue(ideas.get("a")!!.tags.isEmpty())
    }

    @Test
    fun deletionNotifiesIdeaAndLinkObservers() = runTest {
        ideas.create(idea("a", tags = listOf("ui")))
        ideas.create(idea("b"))
        links.create(link("ab", "a", "b"))
        val initialIdeas = CompletableDeferred<Unit>()
        val initialLinks = CompletableDeferred<Unit>()
        val changedIdeas = CompletableDeferred<Unit>()
        val changedLinks = CompletableDeferred<Unit>()
        val ideasJob = launch {
            ideas.list().collect { values ->
                if (values.size == 2) initialIdeas.complete(Unit)
                if (values.map { it.id } == listOf("b")) changedIdeas.complete(Unit)
            }
        }
        val linksJob = launch {
            links.listAll().collect { values ->
                if (values.size == 1) initialLinks.complete(Unit)
                if (values.isEmpty()) changedLinks.complete(Unit)
            }
        }
        withContext(Dispatchers.Default) {
            withTimeout(5000) { initialIdeas.await(); initialLinks.await() }
        }
        ideas.delete("a")
        withContext(Dispatchers.Default) {
            withTimeout(5000) { changedIdeas.await(); changedLinks.await() }
        }
        ideasJob.cancel(); linksJob.cancel()
    }

    @Test
    fun cascadeDeleteNotifiesBothLinkQueries() = runTest {
        ideas.create(idea("a")); ideas.create(idea("b"))
        links.create(link("ab", "a", "b"))
        val initialAll = CompletableDeferred<Unit>()
        val initialForIdea = CompletableDeferred<Unit>()
        val changedAll = CompletableDeferred<Unit>()
        val changedForIdea = CompletableDeferred<Unit>()
        val allJob = launch {
            links.listAll().collect { values ->
                if (values.size == 1) initialAll.complete(Unit)
                if (values.isEmpty()) changedAll.complete(Unit)
            }
        }
        val forIdeaJob = launch {
            links.listForIdea("b").collect { values ->
                if (values.size == 1) initialForIdea.complete(Unit)
                if (values.isEmpty()) changedForIdea.complete(Unit)
            }
        }
        withContext(Dispatchers.Default) {
            withTimeout(5000) { initialAll.await(); initialForIdea.await() }
        }
        db.ideaGraphQueries.deleteIdea("a")
        withContext(Dispatchers.Default) {
            withTimeout(5000) { changedAll.await(); changedForIdea.await() }
        }
        allJob.cancel(); forIdeaJob.cancel()
    }

    @Test
    fun transactionCommitAndRollback() {
        val result = tx.run {
            db.ideaGraphQueries.createTag("a", "committed")
            42
        }
        assertEquals(42, result)
        assertEquals("committed", db.ideaGraphQueries.getTag("a").executeAsOne().name)
        assertFailsWith<IllegalStateException> {
            tx.run {
                db.ideaGraphQueries.createTag("b", "rolled back")
                error("abort")
            }
        }
        assertNull(db.ideaGraphQueries.getTag("b").executeAsOneOrNull())
    }

    @Test
    fun updateIsAtomicOnFailure() = runTest {
        ideas.create(idea("a", "Original", tags = listOf("ui")))
        assertFailsWith<Exception> {
            db.transaction {
                db.ideaGraphQueries.updateIdea("Changed", "", time.toString(), "a")
                db.ideaGraphQueries.addTagToIdea("a", "missing")
            }
        }
        assertEquals("Original", ideas.get("a")!!.title)
        assertEquals(listOf("ui"), ideas.get("a")!!.tags)
    }

    @Test
    fun suggestionsFromDatabase() = runTest {
        ideas.create(idea("source", "Compose design", "Build a screen", listOf("ui", "android")))
        ideas.create(idea("high", "COMPOSE screen", "design design", listOf("ui", "android")))
        ideas.create(idea("low", "compose", tags = listOf("ui")))
        ideas.create(idea("out", "compose", tags = listOf("ui")))
        ideas.create(idea("incoming", "compose", tags = listOf("ui")))
        links.create(link("out-link", "source", "out")); links.create(link("in-link", "incoming", "source"))
        val suggestions = SuggestLinksUseCase(ideas, links)("source")
        assertEquals(listOf("high", "low"), suggestions.map { it.targetIdeaId })
        assertEquals(listOf(9, 4), suggestions.map { it.score })
        assertEquals("2 shared tags: android, ui; 3 shared keywords: compose, design, screen", suggestions.first().reason)
    }
}
