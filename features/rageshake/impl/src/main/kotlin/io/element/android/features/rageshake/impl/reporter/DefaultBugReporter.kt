/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.rageshake.impl.reporter

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.core.net.toFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import io.element.android.appconfig.RageshakeConfig
import io.element.android.features.rageshake.api.logs.ApplicationInfoLogger
import io.element.android.features.rageshake.api.logs.LOG_DIRECTORY_NAME
import io.element.android.features.rageshake.api.logs.createWriteToFilesConfiguration
import io.element.android.features.rageshake.api.reporter.BugReporter
import io.element.android.features.rageshake.api.reporter.BugReporterListener
import io.element.android.features.rageshake.impl.R
import io.element.android.features.rageshake.impl.crash.CrashDataStore
import io.element.android.features.rageshake.impl.logs.LEGACY_LOG_DIRECTORY_NAME
import io.element.android.features.rageshake.impl.screenshot.ScreenshotHolder
import io.element.android.libraries.androidutils.file.compressFile
import io.element.android.libraries.androidutils.file.safeDelete
import io.element.android.libraries.core.coroutine.CoroutineDispatchers
import io.element.android.libraries.core.data.tryOrNull
import io.element.android.libraries.core.meta.BuildMeta
import io.element.android.libraries.di.annotations.AppCoroutineScope
import io.element.android.libraries.di.annotations.ApplicationContext
import io.element.android.libraries.matrix.api.MatrixClientProvider
import io.element.android.libraries.matrix.api.SdkMetadata
import io.element.android.libraries.matrix.api.core.UserId
import io.element.android.libraries.matrix.api.tracing.TracingService
import io.element.android.libraries.network.useragent.UserAgentProvider
import io.element.android.libraries.sessionstorage.api.SessionStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.io.OutputStreamWriter
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * BugReporter creates and sends the bug reports.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DefaultBugReporter(
    @ApplicationContext private val context: Context,
    @AppCoroutineScope
    private val appCoroutineScope: CoroutineScope,
    private val screenshotHolder: ScreenshotHolder,
    private val crashDataStore: CrashDataStore,
    private val coroutineDispatchers: CoroutineDispatchers,
    private val userAgentProvider: UserAgentProvider,
    private val sessionStore: SessionStore,
    private val buildMeta: BuildMeta,
    private val bugReporterUrlProvider: BugReporterUrlProvider,
    private val sdkMetadata: SdkMetadata,
    private val matrixClientProvider: MatrixClientProvider,
    private val logFolderProvider: LogFolderProvider,
    private val tracingService: TracingService,
    private val applicationInfoLogger: ApplicationInfoLogger,
) : BugReporter {
    companion object {
        // filenames
        private const val LOG_CAT_FILENAME = "logcat.log"
        const val BUG_REPORT_EMAIL = "rezvorck@gmail.com"
    }

    private val logcatCommandDebug = arrayOf("logcat", "-d", "-v", "threadtime", "*:*")
    private var currentTracingLogLevel: String? = null

    private val baseLogDirectory = File(context.cacheDir, LOG_DIRECTORY_NAME)

    /**
     * The folder where the log files are currently written, and read from when sending a bug report.
     */
    @Volatile
    private var currentLogDirectory: File

    init {
        // The legacy log directory mixes the logs of all the accounts, whatever their bug report server.
        // It will not be read nor rotated anymore, so delete it.
        appCoroutineScope.launch(coroutineDispatchers.io) {
            File(context.cacheDir, LEGACY_LOG_DIRECTORY_NAME).deleteRecursively()
        }
        // The log folder must be known synchronously, since it is used to initialize the tracing at startup:
        // this ensures that the application information and the first logs are written to the right folder.
        // It only reads local data (the session database and the enterprise configuration store).
        val initialLogFolder = runBlocking { logFolderProvider.logFolderFlow().first() }
        currentLogDirectory = initialLogFolder.toLogDirectory()
        appCoroutineScope.launch(coroutineDispatchers.io) {
            logFolderProvider.logFolderFlow()
                .map { it to it.toLogDirectory() }
                .filter { (_, logDirectory) -> logDirectory != currentLogDirectory }
                .collect { (logFolder, logDirectory) ->
                    Timber.d("Bug report configuration changed, writing the logs to the log folder $logFolder")
                    currentLogDirectory = logDirectory
                    tracingService.updateWriteToFilesConfiguration(createWriteToFilesConfiguration())
                    // Ensure the logs of the new folder contain the application information
                    applicationInfoLogger.log()
                }
        }
    }

    private fun LogFolder.toLogDirectory(): File {
        return subfolderName()?.let { File(baseLogDirectory, it) } ?: baseLogDirectory
    }

    override suspend fun sendBugReport(
        withDevicesLogs: Boolean,
        withCrashLogs: Boolean,
        withScreenshot: Boolean,
        problemDescription: String,
        canContact: Boolean,
        sendPushRules: Boolean,
        ghIssueNumber: Int?,
        listener: BugReporterListener,
    ) {
        // The report and its attachments are handed over to another app: the user sends them to the developer with
        // Telegram (the preferred way), an email client, or any other app through the share sheet.
        val temporaryFiles = mutableListOf<File>()
        try {
            val (report, attachments) = withContext(coroutineDispatchers.io) {
                val crashCallStack = crashDataStore.crashInfo().first()
                val report = buildString {
                    append(problemDescription)
                    ghIssueNumber?.let {
                        append("\n\nhttps://github.com/rezvorck/valence-android/issues/$it")
                    }
                    if (crashCallStack.isNotEmpty() && withCrashLogs) {
                        append("\n\n\n\n--------------------------------- crash call stack ---------------------------------\n")
                        append(crashCallStack)
                    }
                    append("\n\n\n\n--------------------------------- application information ---------------------------------\n")
                    append("App: ${buildMeta.applicationName} ${buildMeta.versionName} (${buildMeta.applicationId}, ${buildMeta.flavorDescription})\n")
                    append("Git: ${buildMeta.gitRevision} (${buildMeta.gitBranchName})\n")
                    append("SDK: ${sdkMetadata.sdkGitSha}\n")
                    append("Device: ${Build.MODEL.trim()}, Android ${Build.VERSION.RELEASE}\n")
                    append("Locale: ${Locale.getDefault()}\n")
                    append("User agent: ${userAgentProvider.provide()}\n")
                    append("Accounts: ${sessionStore.numberOfSessions()}\n")
                    sessionStore.getLatestSession()?.let { append("Device ID: ${it.deviceId}\n") }
                    append("Can contact: $canContact\n")
                    append("Local time: ${LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME)}\n")
                    currentTracingLogLevel?.let { append("Tracing log level: $it\n") }
                }
                val attachments = mutableListOf<File>()
                var totalSize = 0L
                fun addAttachment(file: File, temporary: Boolean) {
                    totalSize += file.length()
                    attachments.add(file)
                    if (temporary) temporaryFiles.add(file)
                }
                if (withCrashLogs || withDevicesLogs) {
                    saveLogCat()
                        ?.takeIf { it.length() < RageshakeConfig.MAX_LOG_CONTENT_SIZE }
                        ?.let { logCatFile -> compressFile(logCatFile).also { logCatFile.safeDelete() } }
                        ?.let { addAttachment(it, temporary = true) }
                }
                if (withDevicesLogs) {
                    getLogFiles()
                        .sortedByDescending { it.lastModified() }
                        .filter { it.length() < RageshakeConfig.MAX_LOG_CONTENT_SIZE }
                        .mapNotNull { file ->
                            val size = file.length()
                            if (totalSize + size > RageshakeConfig.MAX_LOG_UPLOAD_SIZE) {
                                Timber.w("Could not include the file ${file.name}, the report would be too big")
                                null
                            } else {
                                if (file.extension == "gz") file else tryOrNull { compressFile(file) }?.also { addAttachment(it, temporary = true) }
                            }
                        }
                }
                if (sendPushRules) {
                    sessionStore.getLatestSession()?.userId?.let { UserId(it) }?.let { userId ->
                        matrixClientProvider.getOrNull(userId)?.notificationSettingsService?.getRawPushRules()?.getOrNull()
                    }?.let { pushRules ->
                        File(baseLogDirectory, "push_rules.json").apply { writeBytes(pushRules.toByteArray()) }
                            .let { addAttachment(it, temporary = true) }
                    }
                }
                if (withScreenshot) {
                    screenshotHolder.getFileUri()?.toUri()?.toFile()?.let { addAttachment(it, temporary = false) }
                }
                report to attachments
            }
            listener.onProgress(50)
            withContext(coroutineDispatchers.main) {
                context.startActivity(shareIntent(report, attachments))
            }
            listener.onProgress(100)
            listener.onUploadSucceed()
        } catch (e: CancellationException) {
            listener.onUploadCancelled()
            throw e
        } catch (e: Exception) {
            Timber.e(e, "## sendBugReport() : failed")
            listener.onUploadFailed(e.localizedMessage)
        } finally {
            withContext(coroutineDispatchers.io) {
                temporaryFiles.forEach { it.safeDelete() }
            }
        }
    }

    /** The share sheet with the report as text and, if any, its attachments in a zip archive. */
    private fun shareIntent(report: String, attachments: List<File>): Intent {
        val share = if (attachments.isEmpty()) {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, report)
            }
        } else {
            val zip = File(context.cacheDir, "bugreport/valence-bugreport-${System.currentTimeMillis()}.zip")
            zip.parentFile?.mkdirs()
            ZipOutputStream(zip.outputStream().buffered()).use { output ->
                attachments.forEach { file ->
                    ZipEntry(file.name).apply { time = file.lastModified() }
                        .let { entry ->
                            output.putNextEntry(entry)
                            file.inputStream().use { it.copyTo(output) }
                            output.closeEntry()
                        }
                }
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zip)
            Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, report)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        share.putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.screen_bug_report_email_subject, buildMeta.applicationName, buildMeta.versionName))
        share.putExtra(Intent.EXTRA_EMAIL, arrayOf(BUG_REPORT_EMAIL))
        return Intent.createChooser(share, context.getString(R.string.screen_bug_report_share_title)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    override fun logDirectory(): File {
        return currentLogDirectory.apply {
            mkdirs()
        }
    }

    override fun logRootDirectory(): File {
        return baseLogDirectory.apply {
            mkdirs()
        }
    }

    override fun setCurrentTracingLogLevel(logLevel: String) {
        currentTracingLogLevel = logLevel
    }

    /**
     * @return the files on the log directory.
     */
    private fun getLogFiles(): List<File> {
        return tryOrNull(
            onException = { Timber.e(it, "## getLogFiles() failed") }
        ) {
            val logDirectory = logDirectory()
            logDirectory.listFiles()
                ?.filter {
                    it.isFile &&
                        !it.name.endsWith(LOG_CAT_FILENAME)
                }
        }.orEmpty()
    }

    // ==============================================================================================================
    // Logcat management
    // ==============================================================================================================

    /**
     * Save the logcat.
     *
     * @return the file if the operation succeeds
     */
    override fun saveLogCat(): File? {
        val file = File(baseLogDirectory, LOG_CAT_FILENAME)
        if (file.exists()) {
            file.safeDelete()
        }
        return try {
            file.writer().use {
                getLogCatContent(it)
            }
            file
        } catch (e: Exception) {
            Timber.e(e, "## saveLogCat() : fail to write logcat")
            null
        }
    }

    /**
     * Retrieves the logs.
     *
     * @param streamWriter the stream writer
     */
    private fun getLogCatContent(streamWriter: OutputStreamWriter) {
        val logcatProcess = tryOrNull {
            Runtime.getRuntime().exec(logcatCommandDebug)
        } ?: return
        try {
            val separator = System.lineSeparator()
            logcatProcess.inputStream
                .reader()
                .buffered(RageshakeConfig.MAX_LOG_UPLOAD_SIZE.toInt())
                .forEachLine { line ->
                    streamWriter.append(line)
                    streamWriter.append(separator)
                }
        } catch (e: IOException) {
            Timber.e(e, "getLogCatContent fails")
        }
    }

    private fun countLogLines(file: File): Int {
        return file.reader().useLines { it.count() }
    }

    private fun String.truncateDescription(): String {
        return if (length <= RageshakeConfig.MAX_DESCRIPTION_SIZE) {
            this
        } else {
            take(RageshakeConfig.MAX_DESCRIPTION_SIZE) +
                "\n\n--------------------------------- truncated, see the attached logs ---------------------------------"
        }
    }
}
