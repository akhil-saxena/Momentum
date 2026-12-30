package com.momentum.app.data.repository

import android.content.Context
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.ByteArrayContent
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.api.services.drive.model.File as DriveFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Low-level wrapper around the Google Drive REST API for backup file operations.
 *
 * Must be [initialized][initialize] with a Google account email before use.
 * All network calls run on [Dispatchers.IO].
 */
class GoogleDriveRepository(private val context: Context) {

    private var driveService: Drive? = null

    /**
     * Authenticates and initializes the Drive service client.
     *
     * @param accountEmail the Google account email to authenticate with.
     */
    fun initialize(accountEmail: String) {
        val credential = GoogleAccountCredential.usingOAuth2(
            context, listOf(DriveScopes.DRIVE_FILE)
        ).apply { selectedAccountName = accountEmail }

        driveService = Drive.Builder(
            NetHttpTransport(), GsonFactory.getDefaultInstance(), credential
        ).setApplicationName("Momentum").build()
    }

    /** Returns true if [initialize] has been called and the Drive client is ready. */
    fun isInitialized(): Boolean = driveService != null

    /**
     * Drops the authenticated Drive client.
     *
     * Must be called on sign-out: this repository is a `@Singleton`, so without it
     * [isInitialized] keeps returning true for the rest of the process lifetime and the
     * scheduled [com.momentum.app.util.BackupWorker] carries on uploading to the account the
     * user just disconnected.
     */
    fun clear() {
        driveService = null
    }

    /**
     * Finds or creates the "Momentum Backups" folder in the user's Drive.
     *
     * @return the folder's Drive file ID.
     */
    suspend fun getOrCreateFolder(): String = withContext(Dispatchers.IO) {
        val drive = driveService ?: throw IllegalStateException("Drive not initialized")
        // Check if folder exists
        val result = drive.files().list()
            .setQ("name = 'Momentum Backups' and mimeType = 'application/vnd.google-apps.folder' and trashed = false")
            .setSpaces("drive")
            .setOrderBy("createdTime")
            .setFields("files(id)")
            .execute()

        // Deterministically reuse the earliest-created folder so duplicate "Momentum Backups"
        // folders (e.g. from a past race) don't fragment backups/rotation across folders.
        result.files?.firstOrNull()?.id ?: run {
            // Create folder
            val folder = DriveFile().apply {
                name = "Momentum Backups"
                mimeType = "application/vnd.google-apps.folder"
            }
            drive.files().create(folder).setFields("id").execute().id
        }
    }

    /**
     * Uploads a JSON backup file to the specified Drive folder.
     *
     * @param folderId the parent folder's Drive ID.
     * @param fileName the name for the backup file.
     * @param jsonContent the JSON string to upload.
     * @return the newly created file's Drive ID.
     */
    suspend fun uploadBackup(folderId: String, fileName: String, content: ByteArray, mimeType: String): String =
        withContext(Dispatchers.IO) {
            val drive = driveService ?: throw IllegalStateException("Drive not initialized")
            val metadata = DriveFile().apply {
                name = fileName
                parents = listOf(folderId)
            }
            val media = ByteArrayContent(mimeType, content)
            drive.files().create(metadata, media).setFields("id").execute().id
        }

    /** Replaces the contents and name of a backup already on Drive. */
    suspend fun updateBackup(fileId: String, fileName: String, content: ByteArray, mimeType: String) {
        withContext(Dispatchers.IO) {
            val drive = driveService ?: throw IllegalStateException("Drive not initialized")
            val metadata = DriveFile().apply { name = fileName }
            drive.files().update(fileId, metadata, ByteArrayContent(mimeType, content)).setFields("id").execute()
        }
    }

    /**
     * Lists all backup files in a Drive folder, most recent first.
     *
     * @param folderId the folder to list.
     * @return metadata for each backup file (id, name, modifiedTime, size).
     */
    suspend fun listBackups(folderId: String): List<DriveFile> = withContext(Dispatchers.IO) {
        val drive = driveService ?: throw IllegalStateException("Drive not initialized")
        drive.files().list()
            .setQ("'$folderId' in parents and trashed = false")
            .setOrderBy("modifiedTime desc")
            .setFields("files(id,name,modifiedTime,size)")
            .execute()
            .files ?: emptyList()
    }

    /**
     * Downloads a backup file's contents as a UTF-8 string.
     *
     * @param fileId the Drive file ID to download.
     * @return the file contents as a string.
     */
    suspend fun downloadBackup(fileId: String): ByteArray = withContext(Dispatchers.IO) {
        val drive = driveService ?: throw IllegalStateException("Drive not initialized")
        val outputStream = java.io.ByteArrayOutputStream()
        drive.files().get(fileId).executeMediaAndDownloadTo(outputStream)
        outputStream.toByteArray()
    }

    /**
     * Deletes a file from Google Drive.
     *
     * @param fileId the Drive file ID to delete.
     */
    suspend fun deleteFile(fileId: String) = withContext(Dispatchers.IO) {
        driveService?.files()?.delete(fileId)?.execute()
    }

    /**
     * Removes old backups beyond the retention limit, keeping the most recent ones.
     *
     * @param folderId the backup folder to clean up.
     * @param keepCount number of most recent backups to retain (default 7).
     */
    suspend fun rotateBackups(folderId: String, keepCount: Int = 7) {
        val backups = listBackups(folderId)
        if (backups.size > keepCount) {
            backups.drop(keepCount).forEach { deleteFile(it.id) }
        }
    }
}
