package com.example.data

import kotlinx.coroutines.flow.Flow

class ScriptRepository(private val scriptDao: ScriptDao) {
    val allScripts: Flow<List<SavedScript>> = scriptDao.getAllScripts()
    val allNotes: Flow<List<SavedNote>> = scriptDao.getAllNotes()

    suspend fun insertScript(script: SavedScript): Long {
        return scriptDao.insertScript(script)
    }

    suspend fun deleteScript(script: SavedScript) {
        scriptDao.deleteScript(script)
    }

    suspend fun deleteScriptById(id: Int) {
        scriptDao.deleteScriptById(id)
    }

    suspend fun insertNote(note: SavedNote): Long {
        return scriptDao.insertNote(note)
    }

    suspend fun deleteNote(note: SavedNote) {
        scriptDao.deleteNote(note)
    }

    suspend fun deleteNoteById(id: Int) {
        scriptDao.deleteNoteById(id)
    }
}
