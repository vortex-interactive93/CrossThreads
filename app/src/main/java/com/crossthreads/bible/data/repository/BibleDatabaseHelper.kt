package com.crossthreads.bible.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.FileOutputStream

class BibleDatabaseHelper private constructor(private val context: Context) {

    companion object {
        private const val DB_NAME = "crossthreads.db"
        private const val DB_VERSION = 2
        private const val PREF_DB_VERSION = "pref_db_version"
        private const val PREFS_NAME = "crossthreads_db_prefs"

        @Volatile
        private var INSTANCE: BibleDatabaseHelper? = null

        fun getInstance(context: Context): BibleDatabaseHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: BibleDatabaseHelper(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private var database: SQLiteDatabase? = null

    @Synchronized
    fun getReadableDatabase(): SQLiteDatabase {
        if (database == null || database?.isOpen != true) {
            copyDatabaseIfNeeded()
            val dbFile = context.getDatabasePath(DB_NAME)
            database = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        }
        return database!!
    }

    private fun copyDatabaseIfNeeded() {
        val dbFile = context.getDatabasePath(DB_NAME)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedVersion = prefs.getInt(PREF_DB_VERSION, 0)

        if (!dbFile.exists() || savedVersion != DB_VERSION) {
            dbFile.parentFile?.mkdirs()
            context.assets.open(DB_NAME).use { input ->
                FileOutputStream(dbFile).use { output ->
                    input.copyTo(output)
                }
            }
            prefs.edit().putInt(PREF_DB_VERSION, DB_VERSION).apply()
        }
    }
}
