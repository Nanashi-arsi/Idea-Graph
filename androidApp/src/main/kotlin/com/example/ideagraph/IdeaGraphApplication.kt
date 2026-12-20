package com.example.ideagraph

import android.app.Application
import com.example.ideagraph.shared.data.AndroidSqlDelightDriverFactory
import com.example.ideagraph.shared.sharedModule
import com.example.ideagraph.viewmodel.GraphViewModel
import com.example.ideagraph.viewmodel.IdeaDetailViewModel
import com.example.ideagraph.viewmodel.IdeaEditorViewModel
import com.example.ideagraph.viewmodel.IdeasViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

fun appModule() = module {
    viewModel { IdeasViewModel(get(), get()) }
    viewModel { (id: String) -> IdeaDetailViewModel(id, get(), get(), get(), get(), get(), get()) }
    viewModel { (id: String) -> IdeaEditorViewModel(id, get(), get(), get()) }
    viewModel { GraphViewModel(get(), get()) }
}

class IdeaGraphApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@IdeaGraphApplication)
            modules(sharedModule(AndroidSqlDelightDriverFactory(this@IdeaGraphApplication)), appModule())
        }
    }
}
