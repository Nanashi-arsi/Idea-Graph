package com.example.ideagraph.shared.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import co.touchlab.sqliter.DatabaseConfiguration
import com.example.ideagraph.shared.db.IdeaGraphDatabase

class IosSqlDelightDriverFactory : SqlDelightDriverFactory {
    override fun createDriver(): SqlDriver = NativeSqliteDriver(
        schema = IdeaGraphDatabase.Schema,
        name = "ideagraph.db",
        onConfiguration = { config ->
            config.copy(extendedConfig = DatabaseConfiguration.Extended(foreignKeyConstraints = true))
        },
    )
}
