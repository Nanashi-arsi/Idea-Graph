package com.example.ideagraph.shared

import com.example.ideagraph.shared.data.IdeaGraphDatabaseFactory
import com.example.ideagraph.shared.data.IdeaGraphTransaction
import com.example.ideagraph.shared.data.SqlDelightDriverFactory
import com.example.ideagraph.shared.data.SqlDelightIdeaRepository
import com.example.ideagraph.shared.data.SqlDelightLinkRepository
import com.example.ideagraph.shared.data.SqlDelightTagRepository
import com.example.ideagraph.shared.domain.repository.IdeaRepository
import com.example.ideagraph.shared.domain.repository.LinkRepository
import com.example.ideagraph.shared.domain.repository.TagRepository
import com.example.ideagraph.shared.domain.usecase.AddIdeaUseCase
import com.example.ideagraph.shared.domain.usecase.DeleteIdeaUseCase
import com.example.ideagraph.shared.domain.usecase.GetIdeaUseCase
import com.example.ideagraph.shared.domain.usecase.LinkIdeasUseCase
import com.example.ideagraph.shared.domain.usecase.ListIdeasUseCase
import com.example.ideagraph.shared.domain.usecase.SearchIdeasUseCase
import com.example.ideagraph.shared.domain.usecase.SuggestLinksUseCase
import com.example.ideagraph.shared.domain.usecase.UnlinkIdeasUseCase
import com.example.ideagraph.shared.domain.usecase.UpdateIdeaUseCase
import org.koin.dsl.module

fun sharedModule(driverFactory: SqlDelightDriverFactory) = module {
    single { driverFactory.createDriver() }
    single { IdeaGraphDatabaseFactory.createIdeaGraphDatabase(get()) }
    single { IdeaGraphTransaction(get()) }
    single<IdeaRepository> { SqlDelightIdeaRepository(get(), get()) }
    single<LinkRepository> { SqlDelightLinkRepository(get(), get()) }
    single<TagRepository> { SqlDelightTagRepository(get(), get()) }
    factory { AddIdeaUseCase(get()) }
    factory { UpdateIdeaUseCase(get()) }
    factory { DeleteIdeaUseCase(get()) }
    factory { GetIdeaUseCase(get()) }
    factory { ListIdeasUseCase(get()) }
    factory { SearchIdeasUseCase(get()) }
    factory { LinkIdeasUseCase(get()) }
    factory { UnlinkIdeasUseCase(get()) }
    factory { SuggestLinksUseCase(get(), get()) }
}
