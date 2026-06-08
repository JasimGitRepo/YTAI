package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_notes")
data class SavedNote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val topic: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)
