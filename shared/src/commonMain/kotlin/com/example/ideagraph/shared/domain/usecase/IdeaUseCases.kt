package com.example.ideagraph.shared.domain.usecase

import com.example.ideagraph.shared.domain.model.Idea
import com.example.ideagraph.shared.domain.model.IdeaLink
import com.example.ideagraph.shared.domain.repository.IdeaRepository
import com.example.ideagraph.shared.domain.repository.LinkRepository

class AddIdeaUseCase(private val repository: IdeaRepository) {
    suspend operator fun invoke(idea: Idea) = repository.create(idea)
}

class UpdateIdeaUseCase(private val repository: IdeaRepository) {
    suspend operator fun invoke(idea: Idea) = repository.update(idea)
}

class DeleteIdeaUseCase(private val repository: IdeaRepository) {
    suspend operator fun invoke(id: String) = repository.delete(id)
}

class GetIdeaUseCase(private val repository: IdeaRepository) {
    suspend operator fun invoke(id: String) = repository.get(id)
}

class ListIdeasUseCase(private val repository: IdeaRepository) {
    operator fun invoke() = repository.list()
}

class SearchIdeasUseCase(private val repository: IdeaRepository) {
    operator fun invoke(query: String) = repository.search(query)
}

class LinkIdeasUseCase(private val repository: LinkRepository) {
    suspend operator fun invoke(link: IdeaLink) = repository.create(link)
}

class UnlinkIdeasUseCase(private val repository: LinkRepository) {
    suspend operator fun invoke(id: String) = repository.delete(id)
}
