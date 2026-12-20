package com.example.ideagraph.shared.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.example.ideagraph.shared.db.IdeaGraphDatabase

class AndroidSqlDelightDriverFactory(
    private val context: Context,
    private val openHelperFactory: SupportSQLiteOpenHelper.Factory = FrameworkSQLiteOpenHelperFactory(),
) : SqlDelightDriverFactory {
    override fun createDriver(): SqlDriver = AndroidSqliteDriver(
        schema = IdeaGraphDatabase.Schema,
        context = context,
        name = "ideagraph.db",
        factory = openHelperFactory,
        callback = object : AndroidSqliteDriver.Callback(IdeaGraphDatabase.Schema) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                super.onConfigure(db)
                db.setForeignKeyConstraintsEnabled(true)
            }
        },
    )
}
