package com.arabinote.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.arabinote.app.data.model.ClassNoteEntity

@Database(
    entities = [ClassNoteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ArabiNoteDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile
        private var INSTANCE: ArabiNoteDatabase? = null

        fun getInstance(context: Context): ArabiNoteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArabiNoteDatabase::class.java,
                    "arabinote_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
