package com.example.ideagraph.shared.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.example.ideagraph.shared.db.IdeaGraphDatabase
import com.example.ideagraph.shared.domain.model.Idea
import com.example.ideagraph.shared.domain.model.IdeaLink
import com.example.ideagraph.shared.domain.model.Tag
import com.example.ideagraph.shared.domain.repository.IdeaRepository
import com.example.ideagraph.shared.domain.repository.LinkRepository
import com.example.ideagraph.shared.domain.repository.TagRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.Instant
import kotlin.random.Random

class SqlDelightIdeaRepository(
    database: IdeaGraphDatabase,
    private val transaction: IdeaGraphTransaction = IdeaGraphTransaction(database),
) : IdeaRepository {
    private val queries = database.ideaGraphQueries

    override suspend fun create(idea: Idea) {
        transaction.run {
            queries.createIdea(idea.id, idea.title, idea.body, idea.createdAt.toString(), idea.updatedAt.toString())
            replaceTags(idea)
        }
    }

    override suspend fun update(idea: Idea) {
        transaction.run {
            check(queries.getIdea(idea.id).executeAsOneOrNull() != null) { "Idea not found: ${idea.id}" }
            queries.updateIdea(idea.title, idea.body, idea.updatedAt.toString(), idea.id)
            replaceTags(idea)
        }
    }

    override suspend fun delete(id: String) {
        transaction.run {
            queries.deleteLinksForIdea(id)
            queries.removeAllTagsForIdea(id)
            queries.deleteIdea(id)
        }
    }

    override suspend fun get(id: String): Idea? = transaction.run {
        queries.getIdea(id, ::ideaRecord).executeAsOneOrNull()?.toIdea(
            queries.selectTagsForIdea(id).executeAsList().map { it.name },
        )
    }

    override fun list(): Flow<List<Idea>> = observeIdeas(queries.listIdeas(::ideaRecord).asFlow().mapToList(Dispatchers.Default))

    override fun search(query: String): Flow<List<Idea>> =
        observeIdeas(queries.searchIdeas(query, ::ideaRecord).asFlow().mapToList(Dispatchers.Default))

    override fun allTags(): Flow<List<Tag>> = queries.listTags(::tag).asFlow().mapToList(Dispatchers.Default)

    private fun observeIdeas(rows: Flow<List<IdeaRecord>>): Flow<List<Idea>> = combine(
        rows,
        queries.listIdeaTags().asFlow().mapToList(Dispatchers.Default),
        queries.listTags().asFlow().mapToList(Dispatchers.Default),
    ) { ideas, associations, tags ->
        val namesById = tags.associate { it.id to it.name }
        val namesByIdea = associations.groupBy { it.idea_id }
        ideas.map { idea ->
            val names = namesByIdea[idea.id].orEmpty().mapNotNull { namesById[it.tag_id] }.sorted()
            idea.toIdea(names)
        }
    }

    private fun replaceTags(idea: Idea) {
        queries.removeAllTagsForIdea(idea.id)
        idea.tags.distinct().forEach { name ->
            val tag = queries.findTagByName(name).executeAsOneOrNull()
            val id = tag?.id ?: newTagId().also { queries.createTag(it, name) }
            queries.addTagToIdea(idea.id, id)
        }
    }

    private fun newTagId(): String {
        var id: String
        do {
            id = "tag-${Random.nextLong().toULong().toString(16)}-${Random.nextLong().toULong().toString(16)}"
        } while (queries.getTag(id).executeAsOneOrNull() != null)
        return id
    }
}

class SqlDelightLinkRepository(
    database: IdeaGraphDatabase,
    private val transaction: IdeaGraphTransaction = IdeaGraphTransaction(database),
) : LinkRepository {
    private val queries = database.ideaGraphQueries

    override suspend fun create(link: IdeaLink) {
        transaction.run {
            queries.createLink(link.id, link.fromIdeaId, link.toIdeaId, link.label, link.createdAt.toString())
        }
    }
    override suspend fun delete(id: String) {
        transaction.run { queries.deleteLink(id) }
    }
    override fun listForIdea(ideaId: String): Flow<List<IdeaLink>> =
        queries.selectLinksForIdea(ideaId, ::link).asFlow().mapToList(Dispatchers.Default)
    override fun listAll(): Flow<List<IdeaLink>> = queries.listLinks(::link).asFlow().mapToList(Dispatchers.Default)
}

class SqlDelightTagRepository(
    database: IdeaGraphDatabase,
    private val transaction: IdeaGraphTransaction = IdeaGraphTransaction(database),
) : TagRepository {
    private val queries = database.ideaGraphQueries

    override suspend fun create(tag: Tag) {
        transaction.run { queries.createTag(tag.id, tag.name) }
    }
    override suspend fun delete(id: String) {
        transaction.run {
            queries.removeTagFromAllIdeas(id)
            queries.deleteTag(id)
        }
    }
    override fun list(): Flow<List<Tag>> = queries.listTags(::tag).asFlow().mapToList(Dispatchers.Default)
    override suspend fun findByName(name: String): Tag? =
        queries.findTagByName(name, ::tag).executeAsOneOrNull()
}

private data class IdeaRecord(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: String,
    val updatedAt: String,
) {
    fun toIdea(tags: List<String>) = Idea(id, title, body, tags, Instant.parse(createdAt), Instant.parse(updatedAt))
}

private fun ideaRecord(id: String, title: String, body: String, createdAt: String, updatedAt: String) =
    IdeaRecord(id, title, body, createdAt, updatedAt)

private fun link(id: String, from: String, to: String, label: String?, createdAt: String) =
    IdeaLink(id, from, to, label, Instant.parse(createdAt))

private fun tag(id: String, name: String) = Tag(id, name)
