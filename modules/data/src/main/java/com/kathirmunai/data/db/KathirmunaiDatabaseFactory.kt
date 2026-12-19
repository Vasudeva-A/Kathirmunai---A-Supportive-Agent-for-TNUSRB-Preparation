package com.kathirmunai.data.db

import android.content.Context
import androidx.room.Room
import com.kathirmunai.security.DatabasePassphraseProvider
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Creates the singleton SQLCipher-encrypted Room database using an Android Keystore–protected
 * random 256-bit passphrase. Never falls back to plaintext SQLite.
 */
object KathirmunaiDatabaseFactory {

    const val DB_NAME = "kathirmunai_encrypted.db"

    @Volatile
    private var instance: KathirmunaiDatabase? = null

    fun getInstance(context: Context): KathirmunaiDatabase {
        return instance ?: synchronized(this) {
            instance ?: buildEncryptedDatabase(context.applicationContext).also { instance = it }
        }
    }

    private fun buildEncryptedDatabase(appContext: Context): KathirmunaiDatabase {
        System.loadLibrary("sqlcipher")
        val passphraseProvider = DatabasePassphraseProvider(appContext)
        val passphrase = passphraseProvider.getOrCreatePassphrase()
        val factory = SupportOpenHelperFactory(passphrase)

        return Room.databaseBuilder(
            appContext,
            KathirmunaiDatabase::class.java,
            DB_NAME
        )
            .openHelperFactory(factory)
            .fallbackToDestructiveMigration(dropAllTables = false)
            .build()
    }
}
