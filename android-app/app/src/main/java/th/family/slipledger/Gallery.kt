package th.family.slipledger

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.work.*
import java.util.concurrent.TimeUnit

data class GalleryAlbum(val id: String, val name: String, val count: Int)

data class ImportCandidate(
    val uri: Uri,
    val fingerprint: String = "",
    val fromGallery: Boolean = false,
)

object GalleryAccess {
    fun permissions(): Array<String> =
        when {
            Build.VERSION.SDK_INT >= 34 ->
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                )
            Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    fun full(context: Context): Boolean =
        context.checkSelfPermission(
            if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES
            else Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED

    fun granted(context: Context): Boolean =
        full(context) ||
            (Build.VERSION.SDK_INT >= 34 &&
                context.checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
                    PackageManager.PERMISSION_GRANTED)

    fun status(context: Context): String =
        if (full(context)) "All photos allowed"
        else if (granted(context)) "Selected photos only" else "Gallery access not granted"

    private fun prefs(context: Context) =
        context.getSharedPreferences("gallery-v1", Context.MODE_PRIVATE)

    fun selected(context: Context): Set<String> =
        prefs(context).getStringSet("albums", emptySet()).orEmpty().toSet()

    fun enabled(context: Context): Boolean = prefs(context).getBoolean("enabled", false)

    fun select(context: Context, albums: Set<String>) {
        val prefs = prefs(context)
        val since = prefs.getLong("since", System.currentTimeMillis() / 1000 - 30 * 86400)
        prefs
            .edit()
            .putStringSet("albums", albums)
            .putLong("since", since)
            .putBoolean("enabled", albums.isNotEmpty())
            .apply()
        schedule(context)
    }

    fun disable(context: Context) {
        prefs(context).edit().putBoolean("enabled", false).apply()
        WorkManager.getInstance(context).cancelUniqueWork("gallery-sync")
    }

    fun albums(context: Context): List<GalleryAlbum> {
        if (!granted(context)) return emptyList()
        val counts = linkedMapOf<String, Pair<String, Int>>()
        context.contentResolver
            .query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                arrayOf(
                    MediaStore.Images.Media.BUCKET_ID,
                    MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                ),
                null,
                null,
                null,
            )
            ?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    val old = counts[id]
                    counts[id] = (c.getString(1) ?: "Album") to ((old?.second ?: 0) + 1)
                }
            }
        return counts
            .map { (id, pair) -> GalleryAlbum(id, pair.first, pair.second) }
            .sortedBy { it.name }
    }

    fun candidates(context: Context): List<ImportCandidate> {
        if (!enabled(context)) return emptyList()
        check(granted(context)) { "gallery_permission" }
        val albums = selected(context)
        if (albums.isEmpty()) return emptyList()
        val selection =
            "${MediaStore.Images.Media.BUCKET_ID} IN (${albums.joinToString(","){"?"}}) AND ${MediaStore.Images.Media.DATE_ADDED}>=? AND ${MediaStore.Images.Media.IS_PENDING}=0"
        val args = albums.toList() + prefs(context).getLong("since", 0).toString()
        val projection =
            arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.DATE_MODIFIED,
            )
        val out = ArrayList<ImportCandidate>()
        context.contentResolver
            .query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                args.toTypedArray(),
                "${MediaStore.Images.Media._ID} ASC",
            )
            ?.use { c ->
                while (c.moveToNext()) out.add(
                    ImportCandidate(
                        ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            c.getLong(0),
                        ),
                        "${c.getLong(1)}:${c.getLong(2)}",
                        true,
                    )
                )
            }
        return out
    }

    fun schedule(context: Context) {
        if (!enabled(context)) return
        val request =
            PeriodicWorkRequestBuilder<GalleryWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresBatteryNotLow(true)
                        .setRequiresStorageNotLow(true)
                        .build()
                )
                .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork("gallery-sync", ExistingPeriodicWorkPolicy.KEEP, request)
    }
}

class GalleryWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        if (
            !GalleryAccess.enabled(applicationContext) || !GalleryAccess.granted(applicationContext)
        )
            return Result.success()
        return try {
            val repo = (applicationContext as SlipApp).repository
            repo.syncGallery()
            Result.success()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
