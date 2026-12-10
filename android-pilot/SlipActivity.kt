package th.family.slipledger

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import java.math.BigDecimal
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class SlipActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var column: LinearLayout
    private lateinit var store: Store
    private var browser: WebView? = null
    private var screen = 0

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        store = Store(this)
        home()
        receive(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receive(intent)
    }

    private fun layout(title: String) {
        browser?.destroy()
        browser = null
        column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }
        setContentView(ScrollView(this).apply { addView(column) })
        label(title, 26f)
    }

    private fun label(value: String, size: Float = 16f) = TextView(this).apply {
        text = value
        textSize = size
        setPadding(0, 12, 0, 12)
        column.addView(this)
    }

    private fun button(value: String, action: () -> Unit) {
        column.addView(Button(this).apply {
            text = value
            setOnClickListener { action() }
        })
    }

    private fun toast(value: String) {
        Toast.makeText(this, value, Toast.LENGTH_LONG).show()
    }

    private fun home() {
        screen = 0
        layout("สมุดรายจ่ายครอบครัว")
        label("S22 · MAKE by KBank · รุ่นทดลอง")
        label("อ่าน OCR ยังอยู่ระหว่างพัฒนา รายการด้านล่างมาจากยอดที่คุณยืนยันเอง")
        val month = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        val db = store.readableDatabase
        val sum = db.rawQuery("SELECT COALESCE(SUM(amount),0) FROM entries WHERE day LIKE ?", arrayOf("$month%")).use {
            it.moveToFirst()
            it.getLong(0)
        }
        label("รายจ่ายเดือนนี้ ฿" + money(sum), 23f)
        button("เพิ่มรายจ่าย") { edit() }
        button("เลือกภาพสลิป MAKE") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "image/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, 10)
        }
        button("ดูหน้าจอต้นแบบของคุณ") { preview() }
        label("รายการทั้งหมด", 21f)
        db.rawQuery("SELECT id,amount,payee,day,category FROM entries ORDER BY day DESC,id DESC", null).use {
            while (it.moveToNext()) {
                val id = it.getLong(0)
                val amount = it.getLong(1)
                val payee = it.getString(2)
                val day = it.getString(3)
                val category = it.getString(4)
                button("$day · $payee\n฿" + money(amount) + " · $category") { edit(id) }
            }
        }
    }

    private fun money(amount: Long) = BigDecimal.valueOf(amount, 2).toPlainString()

    private fun edit(id: Long? = null, digest: String? = null) {
        val fields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(30, 10, 30, 10)
        }
        fun field(hint: String, value: String = "") = EditText(this).apply {
            this.hint = hint
            setText(value)
            fields.addView(this)
        }
        val amount = field("จำนวนเงิน เช่น 120.50").apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val payee = field("ผู้รับ / ร้านค้า")
        val day = field("วันที่ yyyy-MM-dd", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
        val category = field("หมวด", "ทั่วไป")
        if (id != null) store.readableDatabase.rawQuery(
            "SELECT amount,payee,day,category FROM entries WHERE id=?", arrayOf(id.toString())
        ).use {
            if (!it.moveToFirst()) return
            amount.setText(money(it.getLong(0)))
            payee.setText(it.getString(1))
            day.setText(it.getString(2))
            category.setText(it.getString(3))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(if (id == null) "ยืนยันรายจ่าย" else "แก้รายจ่าย")
            .setView(fields)
            .setNegativeButton("ยกเลิก", null)
            .setPositiveButton("บันทึก", null)
            .apply {
                if (id != null) setNeutralButton("ลบรายการ") { _, _ ->
                    AlertDialog.Builder(this@SlipActivity)
                        .setMessage("ลบรายการนี้?")
                        .setNegativeButton("ยกเลิก", null)
                        .setPositiveButton("ลบ") { _, _ ->
                            store.writableDatabase.delete("entries", "id=?", arrayOf(id.toString()))
                            home()
                        }.show()
                }
            }.create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = runCatching {
                    val number = amount.text.toString().trim()
                    require(number.matches(Regex("[0-9]+(\\.[0-9]{1,2})?")))
                    val satang = BigDecimal(number).movePointRight(2).longValueExact()
                    require(satang > 0)
                    require(payee.text.toString().trim().isNotEmpty())
                    val date = day.text.toString()
                    require(date.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")))
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(date)
                    ContentValues().apply {
                        put("amount", satang)
                        put("payee", payee.text.toString().trim())
                        put("day", date)
                        put("category", category.text.toString().trim().ifEmpty { "ทั่วไป" })
                        if (digest != null) put("digest", digest)
                    }
                }.getOrNull()
                if (value == null) {
                    toast("ตรวจยอดที่มากกว่า 0 ชื่อผู้รับ และวันที่")
                    return@setOnClickListener
                }
                val saved = runCatching {
                    if (id == null) store.writableDatabase.insertOrThrow("entries", null, value)
                    else store.writableDatabase.update("entries", value, "id=?", arrayOf(id.toString())).toLong()
                }
                if (saved.isFailure) {
                    toast("บันทึกไม่ได้ ภาพอาจมีอยู่แล้วหรือพื้นที่ไม่พอ")
                } else {
                    dialog.dismiss()
                    home()
                }
            }
        }
        dialog.show()
    }

    @Deprecated("Platform activity result")
    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        super.onActivityResult(request, result, data)
        if (request == 10 && result == RESULT_OK) data?.data?.let { importImage(it) }
    }

    private fun receive(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)?.let { importImage(it) }
        }
    }

    private fun importImage(uri: Uri) {
        toast("กำลังตรวจภาพซ้ำ")
        executor.execute {
            val result = runCatching {
                require(contentResolver.getType(uri)?.startsWith("image/") == true)
                val hash = MessageDigest.getInstance("SHA-256")
                contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val size = input.read(buffer)
                        if (size < 0) break
                        total += size
                        require(total <= 25L * 1024 * 1024)
                        hash.update(buffer, 0, size)
                    }
                    require(total > 0)
                } ?: error("Image unavailable")
                hash.digest().joinToString("") { "%02x".format(it) }
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                result.onSuccess { digest ->
                    val exists = store.readableDatabase.rawQuery(
                        "SELECT id FROM entries WHERE digest=?", arrayOf(digest)
                    ).use { it.moveToFirst() }
                    if (exists) toast("ภาพนี้มีรายการที่บันทึกแล้ว")
                    else edit(digest = digest)
                }.onFailure { toast("เปิดภาพไม่ได้ หรือภาพใหญ่เกิน 25 MB กรุณาเลือกใหม่") }
            }
        }
    }

    private fun preview() {
        screen = 1
        val view = WebView(this)
        browser = view
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            blockNetworkLoads = true
        }
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                return request.url.scheme != "https" || request.url.host != "app.local"
            }
            override fun shouldInterceptRequest(view: WebView, request: android.webkit.WebResourceRequest): android.webkit.WebResourceResponse? {
                if (request.url.host == "app.local" && request.url.path == "/prototype.html") {
                    return android.webkit.WebResourceResponse("text/html", "UTF-8", assets.open("prototype.html"))
                }
                return android.webkit.WebResourceResponse("text/plain", "UTF-8", java.io.ByteArrayInputStream(ByteArray(0)))
            }
        }
        setContentView(view)
        toast("ต้นแบบใช้ยอดตัวอย่าง กดย้อนกลับเพื่อเปิดสมุดจริง")
        view.loadUrl("https://app.local/prototype.html")
    }

    @Deprecated("Platform back")
    override fun onBackPressed() {
        if (screen == 1) home() else super.onBackPressed()
    }

    override fun onDestroy() {
        browser?.destroy()
        executor.shutdownNow()
        store.close()
        super.onDestroy()
    }

    private class Store(activity: Activity) : SQLiteOpenHelper(activity, "pilot.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE entries (id INTEGER PRIMARY KEY, amount INTEGER NOT NULL CHECK(amount>0), payee TEXT NOT NULL, day TEXT NOT NULL, category TEXT NOT NULL, digest TEXT UNIQUE)")
        }
        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            error("Unsupported database version")
        }
    }
}
