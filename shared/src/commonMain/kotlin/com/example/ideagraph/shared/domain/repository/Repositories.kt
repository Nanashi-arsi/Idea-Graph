package com.example.ideagraph.shared.domain.repository

import com.example.ideagraph.shared.domain.model.Idea
import com.example.ideagraph.shared.domain.model.IdeaLink
import com.example.ideagraph.shared.domain.model.Tag
import kotlinx.coroutines.flow.Flow

interface IdeaRepository {
    suspend fun create(idea: Idea)
    suspend fun update(idea: Idea)
    suspend fun delete(id: String)
    suspend fun get(id: String): Idea?
    fun list(): Flow<List<Idea>>
    fun search(query: String): Flow<List<Idea>>
    fun allTags(): Flow<List<Tag>>
}

interface LinkRepository {
    suspend fun create(link: IdeaLink)
    suspend fun delete(id: String)
    fun listForIdea(ideaId: String): Flow<List<IdeaLink>>
    fun listAll(): Flow<List<IdeaLink>>
}

interface TagRepository {
    suspend fun create(tag: Tag)
    suspend fun delete(id: String)
    fun list(): Flow<List<Tag>>
    suspend fun findByName(name: String): Tag?
}
