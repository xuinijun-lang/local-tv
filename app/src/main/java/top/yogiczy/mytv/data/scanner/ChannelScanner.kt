package io.github.localtv.data.scanner

import android.content.Context
import android.content.ContentUris
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.localtv.data.entities.Channel
import io.github.localtv.data.entities.Episode
import io.github.localtv.utils.Loggable
import java.io.File
import java.util.Locale

class ChannelScanner(
    context: Context,
    private val fileNameParser: FileNameParser = FileNameParser(),
    private val posterLoader: PosterLoader = PosterLoader(context),
) : Loggable("ChannelScanner") {
    private val appContext = context.applicationContext

    suspend fun scanFirstChannel(rootPaths: List<String> = emptyList()): ScanResult =
        withContext(Dispatchers.IO) {
            scanFirstChannelSync(rootPaths)
        }

    suspend fun scan(rootPaths: List<String> = emptyList()): ScanResult =
        withContext(Dispatchers.IO) {
            scanSync(rootPaths)
        }

    fun scanFirstChannelSync(rootPaths: List<String> = emptyList()): ScanResult {
        val startedAt = System.currentTimeMillis()
        val usbRoots = detectUsbPaths()
        val localRoots = detectLocalStoragePaths()
        val detectedRoots = (usbRoots + localRoots).distinct()
        val roots = (resolveScanRoots(rootPaths) + localRoots.map { File(it) })
            .distinctBy { it.absolutePath }
        val finishedAtIfNoRoots = System.currentTimeMillis()
        if (roots.isEmpty()) {
            return ScanResult(
                isUsbDetected = false,
                detectedRoots = detectedRoots,
                scanStartedAt = startedAt,
                scanFinishedAt = finishedAtIfNoRoots,
            )
        }

        val videoFiles = roots
            .flatMap { scanRoot(it) }
            .distinctBy { it.absolutePath }
        val channels = buildChannels(videoFiles, includeDuration = false)
        val finishedAt = System.currentTimeMillis()

        return ScanResult(
            channels = channels,
            isUsbDetected = true,
            isEmpty = channels.isEmpty(),
            scannedRoots = roots.map { it.absolutePath },
            detectedRoots = detectedRoots,
            videoDirs = videoFiles.mapNotNull { it.parentFile?.absolutePath }.distinct().sortedBy(::naturalKey),
            videoFileCount = videoFiles.size,
            scanStartedAt = startedAt,
            scanFinishedAt = finishedAt,
        )
    }

    fun scanSync(rootPaths: List<String> = emptyList()): ScanResult {
        val startedAt = System.currentTimeMillis()
       val usbRoots = detectUsbPaths()
        val localRoots = detectLocalStoragePaths()
        val detectedRoots = (usbRoots + localRoots).distinct()
        val roots = (resolveScanRoots(rootPaths) + localRoots.map { File(it) })
            .distinctBy { it.absolutePath }
        val finishedAtIfNoRoots = System.currentTimeMillis()
        if (roots.isEmpty()) {
            return ScanResult(
                isUsbDetected = false,
                detectedRoots = detectedRoots,
                scanStartedAt = startedAt,
                scanFinishedAt = finishedAtIfNoRoots,
            )
        }

        val mediaStoreChannels = scanMediaStore(roots.map { it.absolutePath })
        val videoFiles = roots
            .flatMap { scanRoot(it) }
            .distinctBy { it.absolutePath }

        val fileChannels = buildChannels(videoFiles, includeDuration = true)
        val channels = mergeMediaStoreChannels(fileChannels, mediaStoreChannels)
        val videoDirs = (videoFiles.mapNotNull { it.parentFile?.absolutePath } +
            channels.map { it.folderPath })
            .filter { it.isNotBlank() }
            .distinct()
            .sortedBy(::naturalKey)
        val finishedAt = System.currentTimeMillis()
        return ScanResult(
            channels = channels,
            isUsbDetected = true,
            isEmpty = channels.isEmpty(),
            scannedRoots = roots.map { it.absolutePath },
            detectedRoots = detectedRoots,
            videoDirs = videoDirs,
            videoFileCount = channels.sumOf { it.episodes.size }.coerceAtLeast(videoFiles.size),
            scanStartedAt = startedAt,
            scanFinishedAt = finishedAt,
        )
    }

    fun detectUsbPaths(): List<String> {
        val candidates = defaultMountParentPaths + storageVolumePaths() + procMountPaths()
        return candidates
            .flatMap { path -> expandRootCandidate(File(path)) + File(path).readableStorageAlias() }
            .filter { it.exists() && it.isDirectory && it.canRead() }
            .filter { !isHiddenDir(it) && !isSkippedStorageDir(it) }
            .map { it.absolutePath }
            .distinct()
    }
fun detectLocalStoragePaths(): List<String> {
        val bases = buildList {
            add(File("/storage/emulated/0"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val sm = appContext.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
                sm?.storageVolumes
                    ?.filter { it.isPrimary }
                    ?.mapNotNull { it.pathOrNull() }
                    ?.map { File(it) }
                    ?.let(::addAll)
            }
            runCatching {
                @Suppress("DEPRECATION")
                add(android.os.Environment.getExternalStorageDirectory())
            }
        }

        return bases
            .distinctBy { it.absolutePath }
            .filter { it.exists() && it.isDirectory && it.canRead() }
            .flatMap { base ->
                localVideoFolderNames.map { File(base, it) }
            }
            .filter { it.exists() && it.isDirectory && it.canRead() && !isHiddenDir(it) }
            .map { it.absolutePath }
            .distinct()
    }
    private fun resolveScanRoots(rootPaths: List<String>): List<File> {
        val configuredPaths = rootPaths
            .map { File(it) }
            .filter { it.exists() && it.isDirectory && it.canRead() }

        val roots = configuredPaths
            .flatMap { expandRootCandidate(it) }
            .filter { it.exists() && it.isDirectory && it.canRead() }
            .distinctBy { it.absolutePath }

        return roots.ifEmpty { detectUsbPaths().map { File(it) } }
    }

    private fun expandRootCandidate(root: File): List<File> {
        if (!root.exists() || !root.isDirectory || !root.canRead()) return emptyList()

        return if (root.absolutePath.trimEnd('/') in mountParentPaths) {
            root.listFiles()
                .orEmpty()
                .filter { it.isDirectory && !isHiddenDir(it) && !isSkippedStorageDir(it) }
                .map(::normalizeReadableRoot)
                .distinctBy { it.absolutePath }
        } else {
            listOf(normalizeReadableRoot(root))
        }
    }

    private fun storageVolumePaths(): List<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return emptyList()
        val storageManager = appContext.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
            ?: return emptyList()
        return storageManager.storageVolumes
            .filter { it.isRemovable }
            .mapNotNull { it.pathOrNull() }
    }

    private fun StorageVolume.pathOrNull(): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            directory?.absolutePath?.let { return it }
        }

        return runCatching {
            javaClass.getMethod("getPath").invoke(this) as? String
        }.getOrNull()
    }

    private fun procMountPaths(): List<String> =
        runCatching {
            File("/proc/mounts").readLines()
                .mapNotNull { line ->
                    val parts = line.split(' ')
                    val path = parts.getOrNull(1)?.replace("\\040", " ") ?: return@mapNotNull null
                    val type = parts.getOrNull(2).orEmpty()
                    path.takeIf { isPossibleUsbMountPath(it, type) }
                }
        }.getOrDefault(emptyList())

    private fun isPossibleUsbMountPath(path: String, type: String): Boolean {
        if (path.contains("/emulated") || path == "/storage/self") return false
        val isKnownPath = usbPathPrefixes.any { path == it.trimEnd('/') || path.startsWith(it) }
        val isKnownType = type in removableFileSystemTypes || type.startsWith("fuse")
        return isKnownPath && isKnownType
    }

    private fun scanRoot(root: File): List<File> {
        val children = root.listFiles()
            .orEmpty()
            .sortedBy { naturalKey(it.name) }

        val directVideos = children
            .filter { it.isFile && isVideoFile(it.name) }

        val childVideos = children
            .filter { it.isDirectory && !isHiddenDir(it) }
            .flatMap { scanDirectory(it, depth = 0) }

        return directVideos + childVideos
    }

    private fun scanDirectory(dir: File, depth: Int): List<File> {
        if (depth > MAX_SCAN_DEPTH || isHiddenDir(dir)) return emptyList()

        val children = dir.listFiles()
            .orEmpty()
            .sortedBy { naturalKey(it.name) }

        val videos = children.filter { it.isFile && isVideoFile(it.name) }
        val nestedVideos = children
            .filter { it.isDirectory && !isHiddenDir(it) }
            .flatMap { scanDirectory(it, depth + 1) }

        return videos + nestedVideos
    }

    private fun containsVideoFile(dir: File, maxDepth: Int): Boolean {
        if (maxDepth < 0 || isHiddenDir(dir)) return false
        val children = dir.listFiles() ?: return false
        if (children.any { it.isFile && isVideoFile(it.name) }) return true
        return children
            .filter { it.isDirectory && !isHiddenDir(it) }
            .any { containsVideoFile(it, maxDepth - 1) }
    }

    private fun buildChannels(
        videoFiles: List<File>,
        includeDuration: Boolean,
    ): List<Channel> {
        val grouped = videoFiles.groupBy { resolveChannelFolder(it) }

        return grouped
            .mapNotNull { (folder, files) -> buildChannel(folder, files, includeDuration) }
            .sortedWith(channelComparator)
    }

    private fun scanMediaStore(rootPaths: List<String>): List<Channel> {
        val rootPrefixes = rootPaths
            .map { it.trim().trimEnd('/') }
            .filter { it.isNotEmpty() }

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.RELATIVE_PATH,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION,
        )

        val videos = mutableListOf<MediaVideo>()
        runCatching {
            appContext.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                null,
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                val displayNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val relativePathColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.RELATIVE_PATH)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)

                while (cursor.moveToNext()) {
                    val dataPath = cursor.getString(dataColumn).orEmpty()
                    val mediaFile = resolveMediaStoreFile(dataPath) ?: continue
                    if (!matchesRoot(mediaFile.absolutePath, rootPrefixes)) continue
                    if (hasSkippedPathSegment(mediaFile)) continue

                    val id = cursor.getLong(idColumn)
                    videos += MediaVideo(
                        uri = ContentUris.withAppendedId(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                            id,
                        ).toString(),
                        dataPath = mediaFile.absolutePath,
                        displayName = mediaFile.name.ifBlank { cursor.getString(displayNameColumn).orEmpty() },
                        relativePath = cursor.getString(relativePathColumn).orEmpty(),
                        fileSize = cursor.getLong(sizeColumn).takeIf { it > 0L } ?: mediaFile.length(),
                        duration = cursor.getLong(durationColumn),
                    )
                }
            }
        }.onFailure {
            log.w("查询 MediaStore 视频失败", it)
        }

        return buildMediaStoreChannels(videos)
    }

    private fun buildMediaStoreChannels(videos: List<MediaVideo>): List<Channel> {
        return videos
            .groupBy { resolveChannelFolder(File(it.dataPath)).absolutePath }
            .mapNotNull { (channelKey, items) ->
                val episodes = items.map { video ->
                    val parsed = fileNameParser.parse(video.displayName)
                    Episode(
                        filePath = video.uri,
                        playbackKey = video.dataPath,
                        fileName = video.displayName,
                        displayName = parsed.displayName,
                        seasonNumber = parsed.seasonNumber,
                        episodeNumber = parsed.episodeNumber,
                        fileSize = video.fileSize,
                        duration = video.duration,
                    )
                }.sortedWith(episodeComparator)

                if (episodes.isEmpty()) {
                    null
                } else {
                    val channelFolder = File(channelKey)
                    val baseChannel = Channel(
                        name = channelFolder.name.normalizeChannelName(),
                        folderPath = channelKey,
                        episodes = episodes,
                    )
                    baseChannel.copy(posterPath = posterLoader.loadPosterPath(baseChannel))
                }
            }
            .sortedWith(channelComparator)
    }

    private fun buildChannel(
        folder: File,
        files: List<File>,
        includeDuration: Boolean,
    ): Channel? {
        val episodes = files
            .map { file ->
                val parsed = fileNameParser.parse(file.name)
                Episode(
                    filePath = file.absolutePath,
                    playbackKey = file.absolutePath,
                    fileName = file.name,
                    displayName = parsed.displayName,
                    seasonNumber = parsed.seasonNumber,
                    episodeNumber = parsed.episodeNumber,
                    fileSize = file.length(),
                    duration = if (includeDuration) extractDuration(file) else 0L,
                )
            }
            .sortedWith(episodeComparator)

        if (episodes.isEmpty()) return null

        val baseChannel = Channel(
            name = folder.name.normalizeChannelName(),
            folderPath = folder.absolutePath,
            episodes = episodes,
        )
        return baseChannel.copy(posterPath = posterLoader.loadPosterPath(baseChannel))
    }

    private fun mergeMediaStoreChannels(
        fileChannels: List<Channel>,
        mediaStoreChannels: List<Channel>,
    ): List<Channel> {
        if (mediaStoreChannels.isEmpty()) return fileChannels
        if (fileChannels.isEmpty()) return mediaStoreChannels

        val mediaEpisodesByPlaybackKey = mediaStoreChannels
            .flatMap { it.episodes }
            .associateBy { it.playbackKey.ifBlank { it.filePath } }
        val mediaChannelsByFolderPath = mediaStoreChannels.associateBy { it.folderPath }

        return fileChannels
            .map { channel ->
                val episodes = channel.episodes.map { episode ->
                    mediaEpisodesByPlaybackKey[episode.playbackKey] ?: episode
                }
                channel.copy(
                    episodes = episodes.sortedWith(episodeComparator),
                    posterPath = channel.posterPath ?: mediaChannelsByFolderPath[channel.folderPath]?.posterPath,
                )
            }
            .sortedWith(channelComparator)
    }

    private fun resolveChannelFolder(file: File): File {
        val directParent = file.parentFile ?: return file
        findScrapedSeriesRoot(directParent)?.let { return it }

        return if (isSeasonLikeDir(directParent)) {
            directParent.parentFile ?: directParent
        } else {
            directParent
        }
    }

    private fun findScrapedSeriesRoot(start: File): File? {
        var current: File? = start
        repeat(MAX_SCAN_DEPTH + 2) {
            val dir = current ?: return null
            if (containsSeriesMetadata(dir)) return dir
            current = dir.parentFile
        }
        return null
    }

    private fun containsSeriesMetadata(dir: File): Boolean =
        File(dir, "tvshow.nfo").exists() ||
            File(dir, "season01-poster.jpg").exists() ||
            File(dir, "season1-poster.jpg").exists()

    private fun isSeasonLikeDir(dir: File): Boolean {
        val name = dir.name.trim()
        return seasonDirPatterns.any { it.containsMatchIn(name) }
    }

    private fun matchesRoot(dataPath: String, rootPrefixes: List<String>): Boolean {
        if (dataPath.isBlank()) return true
        if (rootPrefixes.isEmpty()) return true
        return rootPrefixes.any { root ->
            root == "/storage" ||
                root == "/mnt/media_rw" ||
                dataPath == root ||
                dataPath.startsWith("$root/")
        }
    }

    private fun isVideoFile(name: String): Boolean {
        val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return extension in videoExtensions
    }

    private fun isHiddenDir(dir: File): Boolean {
        val name = dir.name
        return name.startsWith(".") ||
            name in skippedDirNames ||
            name.startsWith("Android", ignoreCase = true)
    }

    private fun hasSkippedPathSegment(file: File): Boolean {
        var current = file.parentFile
        while (current != null) {
            if (isHiddenDir(current) || isSkippedStorageDir(current)) return true
            current = current.parentFile
        }
        return false
    }

    private fun isSkippedStorageDir(dir: File): Boolean =
        dir.name in skippedStorageDirNames

    private fun resolveMediaStoreFile(dataPath: String): File? {
        if (dataPath.isBlank()) return null

        val file = File(dataPath)
        if (file.isReadableVideoFile()) return file

        return file.storageAlias()?.takeIf { it.isReadableVideoFile() }
    }

    private fun File.isReadableVideoFile(): Boolean =
        exists() && isFile && canRead() && isVideoFile(name)

    private fun File.storageAlias(): File? {
        val path = absolutePath
        return when {
            path.startsWith("/storage/") -> {
                val parts = path.removePrefix("/storage/").split('/', limit = 2)
                if (parts.size != 2) null else File("/mnt/media_rw/${parts[0]}/${parts[1]}")
            }

            path.startsWith("/mnt/media_rw/") -> {
                val parts = path.removePrefix("/mnt/media_rw/").split('/', limit = 2)
                if (parts.size != 2) null else File("/storage/${parts[0]}/${parts[1]}")
            }

            else -> null
        }
    }

    private fun File.readableStorageAlias(): List<File> =
        listOfNotNull(this, storageAlias())
            .filter { it.exists() && it.isDirectory && it.canRead() }
            .distinctBy { it.absolutePath }

    private fun extractDuration(file: File): Long {
        return runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(appContext, android.net.Uri.fromFile(file))
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } finally {
                retriever.release()
            }
        }.onFailure {
            log.w("读取视频时长失败: ${file.absolutePath}", it)
        }.getOrDefault(0L)
    }

    private fun normalizeReadableRoot(root: File): File {
        val path = root.absolutePath
        if (!path.startsWith("/mnt/media_rw/")) return root

        val volumeName = root.name
        val storageAlias = File("/storage/$volumeName")
        return if (storageAlias.exists() && storageAlias.isDirectory && storageAlias.canRead()) {
            storageAlias
        } else {
            root
        }
    }

    private fun String.normalizeChannelName(): String =
        replace('_', ' ')
            .replace('.', ' ')
            .trim()
            .ifEmpty { this }

    private fun naturalKey(value: String): String =
        value.lowercase(Locale.ROOT).replace(Regex("""\d+""")) {
            it.value.padStart(10, '0')
        }

    private val episodeComparator = compareBy<Episode>(
        { it.seasonNumber ?: Int.MAX_VALUE },
        { it.episodeNumber ?: Int.MAX_VALUE },
        { naturalKey(it.fileName) },
    )

    private val channelComparator = compareBy<Channel> { naturalKey(it.name) }

    companion object {
        private const val MAX_SCAN_DEPTH = 4

        private val mountParentPaths = setOf(
            "/mnt/media_rw",
            "/storage",
            "/mnt/usb_storage",
            "/storage/usb_storage",
            "/mnt/usb",
            "/mnt/usbhost",
            "/storage/usbhost",
            "/storage/external_storage",
            "/mnt/sda",
        )
        private val localVideoFolderNames = listOf(
            "Movies",
            "LocalTV",
            "TV",
            "Download",
            "DCIM",
        )
        private val defaultMountParentPaths = listOf(
            "/mnt/media_rw/",
            "/storage/",
            "/mnt/usb_storage/",
            "/storage/usb_storage/",
            "/mnt/usb/",
            "/mnt/usbhost/",
            "/storage/usbhost/",
            "/storage/external_storage/",
            "/mnt/sda/",
            "/storage/udisk/",
            "/mnt/udisk/",
        )
        private val usbPathPrefixes = listOf(
            "/mnt/media_rw/",
            "/storage/",
            "/mnt/usb_storage/",
            "/storage/usb_storage/",
            "/mnt/usb/",
            "/mnt/usbhost/",
            "/storage/usbhost/",
            "/storage/external_storage/",
            "/mnt/sda/",
            "/storage/udisk/",
            "/mnt/udisk/",
        )
        private val removableFileSystemTypes = setOf(
            "vfat",
            "exfat",
            "ntfs",
            "ntfs3",
            "fuseblk",
            "sdcardfs",
            "esdfs",
        )
        private val skippedStorageDirNames = setOf("emulated", "self")
        private val skippedDirNames = setOf(
            "Android",
            "LOST.DIR",
            "System Volume Information",
            "\$RECYCLE.BIN",
        )
        private val seasonDirPatterns = listOf(
            Regex("""^season\s*\d+""", RegexOption.IGNORE_CASE),
            Regex("""^s\d+""", RegexOption.IGNORE_CASE),
            Regex("""^第\s*\d+\s*季"""),
            Regex("""^\d+\s*第\s*[\d一二三四五六七八九十]+\s*季"""),
        )
        private val videoExtensions = setOf(
            "mp4",
            "mkv",
            "avi",
            "mov",
            "wmv",
            "flv",
            "m4v",
            "ts",
            "m2ts",
            "webm",
            "rmvb",
            "3gp",
        )
    }

    private data class MediaVideo(
        val uri: String,
        val dataPath: String,
        val displayName: String,
        val relativePath: String,
        val fileSize: Long,
        val duration: Long,
    )
}

data class ScanResult(
    val channels: List<Channel> = emptyList(),
    val isUsbDetected: Boolean = false,
    val isEmpty: Boolean = true,
    val scannedRoots: List<String> = emptyList(),
    val detectedRoots: List<String> = emptyList(),
    val videoDirs: List<String> = emptyList(),
    val videoFileCount: Int = 0,
    val scanStartedAt: Long = 0L,
    val scanFinishedAt: Long = 0L,
    val errorMessage: String? = null,
)
