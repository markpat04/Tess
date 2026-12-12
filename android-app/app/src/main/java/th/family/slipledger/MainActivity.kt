package th.family.slipledger

import th.family.slipledger.designsystem.*
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun money(value: Long) = "THB " + "%,.2f".format(java.util.Locale.US, BigDecimal.valueOf(value, 2))

fun expense(entry: Entry) =
    when (entry.kind) {
        "Expense" -> entry.amount + entry.fee
        "Refund" -> -entry.amount
        "Transfer" -> entry.fee
        else -> 0
    }

class MainActivity : ComponentActivity() {
    private val model by lazy { (application as SlipApp).repository }
    private val sourcePrefs by lazy { getSharedPreferences("sources", MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())
    private var albums by mutableStateOf<List<GalleryAlbum>?>(null)
    private var accessStatus by mutableStateOf("")
    private var backupPassword = ""
    private val lockGate = AppLockGate(enabled = { AppLock.enabled(this) })
    private val scanChanged = Runnable { if (GalleryAccess.enabled(this)) model.scanGallery() }
    private val observer =
        object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                handler.removeCallbacks(scanChanged)
                handler.postDelayed(scanChanged, 1800)
            }
        }
    private val permissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            accessStatus = GalleryAccess.status(this)
            if (GalleryAccess.granted(this)) loadAlbums()
            else
                model.message.value =
                    "Gallery access was not granted. You can select or share individual slips."
        }
    private val picker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { model.import(it) }
        }
    private val folderPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null)
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                    sourcePrefs.edit().putString("folder", uri.toString()).apply()
                    model.scanFolder(uri)
                } catch (e: SecurityException) {
                    model.message.value =
                        "Cannot connect the folder. Allow Gallery access or share a slip."
                }
        }
    private val backupWriter =
        registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { uri ->
            uri?.let { model.backup(it, backupPassword, false) }
            backupPassword = ""
        }
    private val backupReader =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { model.backup(it, backupPassword, true) }
            backupPassword = ""
        }

    private fun requestGallery() {
        permissionRequest.launch(GalleryAccess.permissions())
    }

    private fun loadAlbums() {
        lifecycleScope.launch {
            albums =
                withContext(Dispatchers.IO) {
                    runCatching { GalleryAccess.albums(this@MainActivity) }
                        .getOrDefault(emptyList())
                }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SecureWindow.apply(this)
        // Warm the OCR models off the main thread once the first frame is drawn.
        window.decorView.post {
            android.view.Choreographer.getInstance().postFrameCallback {
                (application as SlipApp).slipReader.preload()
            }
        }
        setContent {
            FamilySlip(
                model,
                onImport = { picker.launch(arrayOf("image/*")) },
                onGallery = { requestGallery() },
                onAlbums = { if (GalleryAccess.granted(this)) loadAlbums() else requestGallery() },
                onFolder = { folderPicker.launch(null) },
                onScan = {
                    model.scanGallery()
                    sourcePrefs.getString("folder", null)?.let { model.scanFolder(Uri.parse(it)) }
                },
                galleryStatus = accessStatus,
                onDisableGallery = {
                    GalleryAccess.disable(this)
                    accessStatus = GalleryAccess.status(this) + " · Automatic scans paused"
                },
                onBackup = { password, restore ->
                    backupPassword = password
                    if (restore) backupReader.launch(arrayOf("*/*"))
                    else backupWriter.launch("family-slip-${LocalDate.now()}.fsbackup")
                },
            )
            albums?.let { visible ->
                AlbumDialog(
                    visible,
                    GalleryAccess.selected(this),
                    onDismiss = { albums = null },
                    onSave = { selected ->
                        GalleryAccess.select(this, selected)
                        albums = null
                        accessStatus = GalleryAccess.status(this)
                        model.scanGallery()
                    },
                )
            }
            if (lockGate.locked) {
                val theme = appThemes[model.state.collectAsState().value.theme.coerceIn(appThemes.indices)]
                AppLockOverlay(theme) { unlock() }
            }
        }
        accept(intent)
    }

    private fun unlock() {
        if (AppLock.available(this)) AppLock.prompt(this) { lockGate.unlocked() }
        else lockGate.unlocked()
    }

    override fun onStart() {
        super.onStart()
        lockGate.onStart()
        if (lockGate.locked) unlock()
        contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            observer,
        )
    }

    override fun onResume() {
        super.onResume()
        accessStatus = GalleryAccess.status(this)
        if (GalleryAccess.enabled(this) && GalleryAccess.granted(this)) model.scanGallery()
        sourcePrefs.getString("folder", null)?.let { model.scanFolder(Uri.parse(it)) }
    }

    override fun onStop() {
        lockGate.onStop()
        handler.removeCallbacks(scanChanged)
        contentResolver.unregisterContentObserver(observer)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        accept(intent)
    }

    private fun accept(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            @Suppress("DEPRECATION") val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            uri?.let { model.import(it) }
            intent.action = null
        }
    }
}
