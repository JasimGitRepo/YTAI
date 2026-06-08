package com.example.data

import kotlinx.coroutines.flow.Flow

class ScriptRepository(private val scriptDao: ScriptDao) {
    val allScripts: Flow<List<SavedScript>> = scriptDao.getAllScripts()

    suspend fun insertScript(script: SavedScript): Long {
        return scriptDao.insertScript(script)
    }

    suspend fun deleteScript(script: SavedScript) {
        scriptDao.deleteScript(script)
    }

    suspend fun deleteScriptById(id: Int) {
        scriptDao.deleteScriptById(id)
    }
}
