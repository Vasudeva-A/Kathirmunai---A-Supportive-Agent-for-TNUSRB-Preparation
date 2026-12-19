package com.kathirmunai

import android.content.Context
import com.kathirmunai.data.db.KathirmunaiDatabase
import com.kathirmunai.data.db.SyllabusTopicEntity
import com.kathirmunai.data.importer.QuestionPackImporter
import com.kathirmunai.data.repo.KathirmunaiRepository
import org.json.JSONArray

/**
 * Seeds bundled official TNUSRB SI 2025 syllabus and the bundled JR 2023 TET pack
 * into the SQLCipher-encrypted Room database on first launch (strictly idempotent).
 *
 * Uses QuestionPackImporter so pack SHA-256 verification and schema validation run identically
 * to user-imported packs. Blank-option rows (if any) are skipped without alteration, and every
 * needs_review row stays needs_review.
 */
object AssetPackSeeder {

    private const val SYLLABUS_ASSET = "packs/si2025_syllabus.json"
    private const val TET_MANIFEST_ASSET = "packs/tnusrb-si-2023-tet.manifest.json"
    private const val TET_PACK_ASSET = "packs/tnusrb-si-2023-tet.json"

    suspend fun seedIfNeeded(context: Context, database: KathirmunaiDatabase) {
        val repo = KathirmunaiRepository(database)

        if (repo.getSyllabus().isEmpty()) {
            try {
                val raw = context.assets.open(SYLLABUS_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val arr = JSONArray(raw)
                val entities = mutableListOf<SyllabusTopicEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    entities += SyllabusTopicEntity(
                        id = obj.getString("id"),
                        exam = obj.getString("exam"),
                        paper = obj.getString("paper"),
                        subject = obj.getString("subject"),
                        titleTa = obj.getString("title_ta"),
                        titleEn = obj.getString("title_en"),
                        orderIndex = obj.getInt("order_index"),
                        completed = false
                    )
                }
                repo.upsertSyllabusTopics(entities)
            } catch (_: Exception) {
                // Keep app usable even if syllabus asset is missing or malformed
            }
        }

        // Always pass through QuestionPackImporter so higher pack versions (e.g. questions
        // promoted from needs_review -> verified) upgrade cleanly while preserving all
        // user attempts, bookmarks, and syllabus progress.
        try {
            val manifestJson = context.assets.open(TET_MANIFEST_ASSET)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val packBytes = context.assets.open(TET_PACK_ASSET).use { it.readBytes() }
            QuestionPackImporter.importIntoDatabase(
                database = database,
                manifestJson = manifestJson,
                packBytes = packBytes,
                force = false
            )
        } catch (_: Exception) {
            // Integrity mismatch or asset error aborts cleanly without partial writes
        }
    }
}
