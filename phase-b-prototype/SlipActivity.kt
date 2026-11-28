package th.meowjot.slipprototype

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract as Docs
import android.provider.DocumentsContract.Document as Doc
import android.widget.*
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class SlipActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("PROTOTYPE-wipe-me", MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var history: TextView
    private var generation = 0
    private var visible = false
    private val poll = Runnable { scan("ขณะเปิดหน้าทดลอง") }
    private val readFlag = Intent.FLAG_GRANT_READ_URI_PERMISSION

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val margin = (20 * resources.displayMetrics.density).toInt()
            setPadding(margin, margin, margin, margin)
        }
        fun label(size: Float, value: String) = TextView(this).apply {
            textSize = size
            text = value
            column.addView(this)
        }
        label(26f, "ทดลองตรวจพบสลิป")
        label(16f, "เลือกโฟลเดอร์ที่ธนาคารบันทึกรูป แล้วรอสถานะพร้อมก่อนสร้างสลิป")
        column.addView(Button(this).apply {
            text = "เลือกโฟลเดอร์สลิป"
            setOnClickListener {
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                    putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                    addFlags(readFlag or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }, 1)
            }
        })
        status = label(18f, "")
        history = label(16f, "")
        setContentView(ScrollView(this).apply { addView(column) })
        renderHistory()
    }

    override fun onStart() {
        super.onStart()
        visible = true
        scan("เมื่อเปิดหน้าทดลอง")
    }

    override fun onStop() {
        visible = false
        generation++
        handler.removeCallbacks(poll)
        super.onStop()
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    @Deprecated("Uses the platform activity result API")
    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        super.onActivityResult(request, result, data)
        val tree = data?.data ?: return
        if (request != 1 || result != RESULT_OK) return
        val previous = prefs.getString("tree", null)
        try {
            contentResolver.takePersistableUriPermission(tree, readFlag)
        } catch (_: SecurityException) {
            Toast.makeText(this, "ระบบไม่ให้สิทธิ์อ่านโฟลเดอร์ต่อเนื่อง", Toast.LENGTH_LONG).show()
            return
        }
        if (previous != tree.toString()) {
            prefs.edit().clear().putString("tree", tree.toString()).apply()
            previous?.let { runCatching { contentResolver.releasePersistableUriPermission(Uri.parse(it), readFlag) } }
        }
        renderHistory()
        scan("เมื่อเปิดหน้าทดลอง")
    }

    private data class Listing(val source: String, val images: Map<String, String>)

    private fun listImages(tree: Uri): Listing {
        val id = Docs.getTreeDocumentId(tree)
        val root = Docs.buildDocumentUriUsingTree(tree, id)
        val name = contentResolver.query(root, arrayOf(Doc.COLUMN_DISPLAY_NAME), null, null, null)?.use {
            check(it.moveToFirst())
            it.getString(0)
        } ?: error("Folder unavailable")
        val children = Docs.buildChildDocumentsUriUsingTree(tree, id)
        val files = mutableMapOf<String, String>()
        val columns = arrayOf(Doc.COLUMN_DOCUMENT_ID, Doc.COLUMN_MIME_TYPE, Doc.COLUMN_DISPLAY_NAME)
        contentResolver.query(children, columns, null, null, null)?.use {
            check(!it.extras.getBoolean(Docs.EXTRA_LOADING))
            while (it.moveToNext()) {
                if (it.getString(1)?.startsWith("image/") == true) files[it.getString(0)] = it.getString(2)
            }
        } ?: error("Listing unavailable")
        return Listing(name, files)
    }

    private fun scan(mode: String) {
        handler.removeCallbacks(poll)
        val token = ++generation
        if (!visible) return
        val path = prefs.getString("tree", null)
        if (path == null) {
            status.text = "ยังไม่ได้เลือกโฟลเดอร์"
            return
        }
        worker.execute {
            val listing = runCatching { listImages(Uri.parse(path)) }
            handler.post {
                if (!visible || generation != token) return@post
                listing.onSuccess { accept(it, mode) }.onFailure {
                    status.text = "อ่านโฟลเดอร์ไม่ได้ ตรวจว่าโฟลเดอร์ยังอยู่และอนุญาตให้อ่าน"
                }
                handler.postDelayed(poll, 3000)
            }
        }
    }

    private fun accept(listing: Listing, mode: String) {
        val ids = listing.images.keys
        val previous = prefs.getStringSet("seen", null)
        val now = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        val entries = JSONArray(prefs.getString("entries", "[]"))
        if (previous == null || previous != ids) {
            if (previous != null) for (id in ids - previous) {
                entries.put("${listing.source} · ${listing.images[id]}\n$now · $mode")
            }
            prefs.edit().putStringSet("seen", ids.toSet()).putString("entries", entries.toString()).apply()
            renderHistory()
        }
        status.text = "พร้อม · ${listing.source}\nรูปในโฟลเดอร์ ${ids.size} รูป · ตรวจล่าสุด $now"
    }

    private fun renderHistory() {
        val entries = JSONArray(prefs.getString("entries", "[]"))
        history.text = buildString {
            append("\nพบรูปใหม่ ${entries.length()} รูป\n")
            for (i in entries.length() - 1 downTo 0) append("\n${entries.getString(i)}\n")
        }
    }
}
