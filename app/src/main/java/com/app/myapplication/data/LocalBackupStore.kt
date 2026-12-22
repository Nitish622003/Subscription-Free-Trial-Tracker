package com.app.myapplication.data

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LocalBackupInfo(
    val file: File,
    val savedAtEpochMs: Long,
    val sizeBytes: Long
)

/**
 * Encrypted local backup files stored in the app's private files directory. Files are written
 * atomically and pruned to a bounded retention window.
 */
object LocalBackupStore {
    const val DIR_NAME = "backups"
    const val MAX_KEEP = 14
    private const val EXTENSION = "rnwb"

    fun dir(context: Context): File = File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    fun list(context: Context): List<LocalBackupInfo> {
        val files = dir(context).listFiles { f -> f.isFile && f.name.endsWith(".$EXTENSION") } ?: return emptyList()
        return files.map { LocalBackupInfo(it, it.lastModified(), it.length()) }
            .sortedByDescending { it.savedAtEpochMs }
    }

    fun write(context: Context, json: String, keep: Int = MAX_KEEP): File {
        val dir = dir(context)
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(Date())
        val target = File(dir, "renewal-backup-$stamp.$EXTENSION")
        val tmp = File(dir, target.name + ".tmp")
        val encrypted = BackupCrypto.encrypt(json.toByteArray(Charsets.UTF_8))
        tmp.writeBytes(encrypted)
        if (!tmp.renameTo(target)) {
            target.writeBytes(encrypted)
            tmp.delete()
        }
        prune(dir, keep)
        return target
    }

    fun readText(file: File): String {
        val bytes = file.readBytes()
        val plain = if (BackupCrypto.isEncrypted(bytes)) BackupCrypto.decrypt(bytes) else bytes
        return plain.toString(Charsets.UTF_8)
    }

    fun delete(file: File) {
        runCatching { file.delete() }
    }

    fun prune(dir: File, keep: Int) {
        val safeKeep = keep.coerceAtLeast(1)
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".$EXTENSION") } ?: return
        files.sortedByDescending { it.lastModified() }.drop(safeKeep).forEach { runCatching { it.delete() } }
    }

    /** Clears all local encrypted backups (used by tests or a future reset flow). */
    fun clear(context: Context) {
        dir(context).listFiles()?.forEach { runCatching { it.delete() } }
    }
}

object BackupManager {
    /** Builds the full v8 backup and saves an encrypted copy locally. */
    suspend fun createLocalBackup(context: Context): File {
        val repo = RenewalRepository(context)
        val settings = SettingsRepository(context)
        val json = Backup.exportJson(
            items = repo.exportAll(),
            settings = settings.currentBackupSettings(),
            payments = repo.exportAllPayments(),
            templates = repo.exportAllTemplates()
        )
        return LocalBackupStore.write(context, json)
    }
}
