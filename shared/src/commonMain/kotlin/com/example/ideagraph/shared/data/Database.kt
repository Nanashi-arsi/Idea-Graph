package com.example.ideagraph.shared.data

import app.cash.sqldelight.db.SqlDriver
import com.example.ideagraph.shared.db.IdeaGraphDatabase

interface SqlDelightDriverFactory {
    fun createDriver(): SqlDriver
}

object IdeaGraphDatabaseFactory {
    fun createIdeaGraphDatabase(driver: SqlDriver): IdeaGraphDatabase = IdeaGraphDatabase(driver)
}

class IdeaGraphTransaction(private val database: IdeaGraphDatabase) {
    fun <T> run(block: () -> T): T = database.transactionWithResult { block() }
}
