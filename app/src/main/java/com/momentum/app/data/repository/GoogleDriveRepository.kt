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

class GoogleDriveRepository(private val context: Context) {

    private var driveService: Drive? = null

    fun initialize(accountEmail: String) {
        val credential = GoogleAccountCredential.usingOAuth2(
            context, listOf(DriveScopes.DRIVE_FILE)
        ).apply { selectedAccountName = accountEmail }

        driveService = Drive.Builder(
            NetHttpTransport(), GsonFactory.getDefaultInstance(), credential
        ).setApplicationName("Momentum").build()
    }

    fun isInitialized(): Boolean = driveService != null

    suspend fun getOrCreateFolder(): String = withContext(Dispatchers.IO) {
        val drive = driveService ?: throw IllegalStateException("Drive not initialized")
        // Check if folder exists
        val result = drive.files().list()
            .setQ("name = 'Momentum Backups' and mimeType = 'application/vnd.google-apps.folder' and trashed = false")
            .setSpaces("drive")
            .execute()

        result.files?.firstOrNull()?.id ?: run {
            // Create folder
            val folder = DriveFile().apply {
                name = "Momentum Backups"
                mimeType = "application/vnd.google-apps.folder"
            }
            drive.files().create(folder).setFields("id").execute().id
        }
    }

    suspend fun uploadBackup(folderId: String, fileName: String, jsonContent: String): String =
        withContext(Dispatchers.IO) {
            val drive = driveService ?: throw IllegalStateException("Drive not initialized")
            val metadata = DriveFile().apply {
                name = fileName
                parents = listOf(folderId)
            }
            val content = ByteArrayContent.fromString("application/json", jsonContent)
            drive.files().create(metadata, content).setFields("id").execute().id
        }

    suspend fun listBackups(folderId: String): List<DriveFile> = withContext(Dispatchers.IO) {
        val drive = driveService ?: throw IllegalStateException("Drive not initialized")
        drive.files().list()
            .setQ("'$folderId' in parents and trashed = false")
            .setOrderBy("createdTime desc")
            .setFields("files(id,name,createdTime,size)")
            .execute()
            .files ?: emptyList()
    }

    suspend fun downloadBackup(fileId: String): String = withContext(Dispatchers.IO) {
        val drive = driveService ?: throw IllegalStateException("Drive not initialized")
        val outputStream = java.io.ByteArrayOutputStream()
        drive.files().get(fileId).executeMediaAndDownloadTo(outputStream)
        outputStream.toString("UTF-8")
    }

    suspend fun deleteFile(fileId: String) = withContext(Dispatchers.IO) {
        driveService?.files()?.delete(fileId)?.execute()
    }

    suspend fun rotateBackups(folderId: String, keepCount: Int = 7) {
        val backups = listBackups(folderId)
        if (backups.size > keepCount) {
            backups.drop(keepCount).forEach { deleteFile(it.id) }
        }
    }
}
