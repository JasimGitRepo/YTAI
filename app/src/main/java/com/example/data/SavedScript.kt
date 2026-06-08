package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_scripts")
data class SavedScript(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val topic: String,
    val initialDraft: String,
    val finalScript: String,
    val linesCount: Int,
    val promptUsed: String,
    val timestamp: Long = System.currentTimeMillis()
)
