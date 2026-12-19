package com.kathirmunai.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        QuestionEntity::class,
        SyllabusTopicEntity::class,
        MockAttemptEntity::class,
        MockAnswerEntity::class,
        BookmarkEntity::class,
        ImportedPackEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class KathirmunaiDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao
    abstract fun syllabusDao(): SyllabusDao
    abstract fun attemptDao(): AttemptDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun importedPackDao(): ImportedPackDao
}
