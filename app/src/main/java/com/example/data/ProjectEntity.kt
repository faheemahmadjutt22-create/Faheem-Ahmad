package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val prompt: String,
    val language: String,
    val duration: String,
    val aspectRatio: String,
    val visualStyle: String,
    val narratorVoice: String,
    val characterVoice: String,
    val scenesJson: String, // Stored as serialized JSON string
    val createdAt: Long = System.currentTimeMillis()
)
