package com.arabinote.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
data class ClassNoteContent(
    val title: String = "",
    val topic: String = "",
    val summary: String = "",
    val keyPoints: List<String> = emptyList(),
    val sections: List<NoteSection> = emptyList(),
    val vocabulary: List<VocabularyItem> = emptyList(),
    val grammarRules: List<GrammarRule> = emptyList(),
    val examples: List<ExampleSentence> = emptyList(),
    val boardNotes: List<String> = emptyList(),
    val homework: List<String> = emptyList(),
    val quickReviewQuestions: List<String> = emptyList()
)

@Serializable
data class NoteSection(
    val heading: String = "",
    val explanationBn: String = "",
    val arabicSnippet: String = ""
)

@Serializable
data class VocabularyItem(
    val arabic: String = "",
    val pronunciationBn: String = "",
    val meaningBn: String = "",
    val wordType: String = "",
    val pluralOrRoot: String = ""
)

@Serializable
data class GrammarRule(
    val ruleTitle: String = "",
    val explanationBn: String = "",
    val patternArabic: String = "",
    val exampleArabic: String = "",
    val exampleMeaningBn: String = ""
)

@Serializable
data class ExampleSentence(
    val arabic: String = "",
    val pronunciationBn: String = "",
    val meaningBn: String = "",
    val noteBn: String = ""
)

@Entity(tableName = "class_notes")
data class ClassNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val topic: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val durationSeconds: Long = 0,
    val audioPath: String = "",
    val boardImagePathsJson: String = "[]",
    val noteContentJson: String = "",
    val rawMarkdown: String = "",
    val vocabCount: Int = 0,
    val grammarCount: Int = 0,
    val status: String = NoteStatus.COMPLETED,
    val errorMessage: String = ""
)

object NoteStatus {
    const val RECORDING = "RECORDING"
    const val PROCESSING = "PROCESSING"
    const val COMPLETED = "COMPLETED"
    const val FAILED = "FAILED"
}
