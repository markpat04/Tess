package th.family.slipledger

import android.app.Application
import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.StrongBoxUnavailableException
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.math.BigDecimal
import java.security.KeyStore
import java.security.MessageDigest
import java.time.LocalDate
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import th.family.slipledger.core.ocr.OcrLine
import th.family.slipledger.core.ocr.OnnxSlipReader
import th.family.slipledger.core.ocr.SlipReader

/** Persistence seam for [LedgerModel]; production uses [EncryptedLedger]. */
interface LedgerStore {
    fun load(): LedgerState
    fun save(state: LedgerState)
    fun saveEvidence(digest: String, bytes: ByteArray)
    fun readEvidence(digest: String): ByteArray?
    fun pruneEvidence(entries: List<Entry>)
}

class EncryptedLedger(context: Context) : LedgerStore {
    private val file = AtomicFile(File(context.filesDir, "ledger-v1.enc"))
    private val evidenceDirectory = File(context.filesDir, "evidence")
    private val key: SecretKey

    init {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        key =
            (ks.getKey("ledger-v1", null) as? SecretKey)
                ?: runCatching { generateKey(strongBox = true) }
                    .recoverCatching { e ->
                        if (e is StrongBoxUnavailableException) generateKey(strongBox = false) else throw e
                    }
                    .getOrThrow()
    }

    /** Prefers a StrongBox-backed key; falls back to the TEE when the device has none. */
    private fun generateKey(strongBox: Boolean): SecretKey =
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply {
                init(
                    KeyGenParameterSpec.Builder(
                            "ledger-v1",
                            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                        )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setIsStrongBoxBacked(strongBox)
                        .build()
                )
            }
            .generateKey()

    override fun saveEvidence(digest: String, bytes: ByteArray) {
        require(digest.matches(Regex("[a-f0-9]{64}")))
        check(evidenceDirectory.exists() || evidenceDirectory.mkdirs())
        val file = AtomicFile(File(evidenceDirectory, "$digest.enc"))
        if (file.baseFile.exists()) return
        val cipher =
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.ENCRYPT_MODE, key)
                updateAAD(digest.toByteArray())
            }
        val output = file.startWrite()
        try {
            output.write(cipher.iv + cipher.doFinal(bytes))
            file.finishWrite(output)
        } catch (e: Exception) {
            file.failWrite(output)
            throw e
        }
    }

    override fun readEvidence(digest: String): ByteArray? {
        if (!digest.matches(Regex("[a-f0-9]{64}"))) return null
        val file = AtomicFile(File(evidenceDirectory, "$digest.enc"))
        if (!file.baseFile.exists()) return null
        val bytes = file.readFully()
        val cipher =
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
                updateAAD(digest.toByteArray())
            }
        return cipher.doFinal(bytes.copyOfRange(12, bytes.size))
    }

    override fun pruneEvidence(entries: List<Entry>) {
        val keep = entries.map { it.evidence + ".enc" }.toSet()
        evidenceDirectory.listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
    }

    override fun load(): LedgerState {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists())
            return LedgerState()
        val bytes = file.readFully()
        require(bytes.size > 28)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        val j =
            JSONObject(String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8))
        return LedgerCodec.decode(j)
    }

    override fun save(state: LedgerState) {
        val j = LedgerCodec.encode(state)
        val cipher =
            Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
        val bytes = cipher.iv + cipher.doFinal(j.toString().toByteArray(Charsets.UTF_8))
        val output = file.startWrite()
        try {
            output.write(bytes)
            file.finishWrite(output)
        } catch (e: Exception) {
            file.failWrite(output)
            throw e
        }
    }
}

object MakeParser {
    private val moneyPattern =
        Regex("(?<![0-9])(?:[0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)\\.[0-9]{2}(?![0-9])")

    private fun amounts(text: String): List<Long> =
        moneyPattern
            .findAll(text)
            .mapNotNull {
                runCatching {
                    BigDecimal(it.value.replace(",", "")).movePointRight(2).longValueExact()
                }
                    .getOrNull()
            }
            .filter { it in 1..999999999999L }
            .distinct()
            .toList()

    fun parse(lines: List<OcrLine>, digest: String): Entry {
        val text = lines.joinToString("\n") { it.text }
        val amountLabel = lines.firstOrNull {
            it.text.trim().equals("Amount", true) || it.text.trim() == "จำนวนเงิน"
        }
        val labeledAmounts =
            amountLabel
                ?.let { label ->
                    lines
                        .filter {
                            it.y >= label.y &&
                                it.y < label.y + 150 &&
                                kotlin.math.abs(it.x - label.x) < 100
                        }
                        .flatMap { amounts(it.text) }
                        .distinct()
                }
                .orEmpty()
        val amount =
            if (labeledAmounts.size == 1) labeledAmounts.single()
            else amounts(text).singleOrNull() ?: 0
        val numericDate =
            Regex("([0-9]{1,2})[/-]([0-9]{1,2})[/-]([0-9]{4})").find(text)?.let { match ->
                runCatching {
                    var year = match.groupValues[3].toInt()
                    if (year > 2400) year -= 543
                    LocalDate.of(
                            year,
                            match.groupValues[2].toInt(),
                            match.groupValues[1].toInt(),
                        )
                        .toString()
                }
                    .getOrNull()
            }
        val englishDate =
            Regex(
                    "(?i)\\b[0-9]{1,2}\\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\\s+[0-9]{4}\\b"
                )
                .find(text)
                ?.let { match ->
                    runCatching {
                        LocalDate.parse(
                                match.value,
                                java.time.format
                                    .DateTimeFormatterBuilder()
                                    .parseCaseInsensitive()
                                    .appendPattern("d MMM uuuu")
                                    .toFormatter(java.util.Locale.ENGLISH)
                                    .withResolverStyle(java.time.format.ResolverStyle.STRICT),
                            )
                            .toString()
                    }
                        .getOrNull()
                }
        val thaiMonths =
            listOf(
                "ม.ค.",
                "ก.พ.",
                "มี.ค.",
                "เม.ย.",
                "พ.ค.",
                "มิ.ย.",
                "ก.ค.",
                "ส.ค.",
                "ก.ย.",
                "ต.ค.",
                "พ.ย.",
                "ธ.ค.",
            )
        val thaiDate =
            thaiMonths.withIndex().firstNotNullOfOrNull { (month, name) ->
                Regex("([0-9]{1,2})\\s*" + Regex.escape(name) + "\\s*([0-9]{2,4})(?![0-9])")
                    .find(text)
                    ?.let { match ->
                        runCatching {
                            var year = match.groupValues[2].toInt()
                            if (year < 100) year += 2500
                            if (year > 2400) year -= 543
                            LocalDate.of(year, month + 1, match.groupValues[1].toInt()).toString()
                        }
                            .getOrNull()
                    }
            }
        val recipientLabel = lines.indexOfFirst {
            it.text.trim().let { t ->
                t == "ไปยัง" || t == "ผู้รับ" || t == "ถึง" || t.equals("To", true)
            }
        }
        val accounts =
            lines
                .filter { Regex("(?i)[x*•]{2,}[-x*•0-9\\s]{4,}").containsMatchIn(it.text) }
                .sortedBy { it.y }
        val recipientFromLayout =
            if (accounts.size == 2) {
                val receiverAccount = accounts.last()
                lines
                    .filter {
                        it.y < receiverAccount.y &&
                            receiverAccount.y - it.y <= 100 &&
                            kotlin.math.abs(it.x - receiverAccount.x) < 70 &&
                            it.confidence >= .8f
                    }
                    .maxByOrNull { it.y }
                    ?.text
                    .orEmpty()
            } else ""
        fun nameBefore(account: OcrLine?): String =
            account
                ?.let { a ->
                    lines
                        .filter {
                            it.y < a.y &&
                                a.y - it.y <= 120 &&
                                kotlin.math.abs(it.x - a.x) < 80 &&
                                it.confidence >= .8f
                        }
                        .maxByOrNull { it.y }
                        ?.text
                }
                .orEmpty()
        fun tail(account: OcrLine?): String =
            account?.text?.filter(Char::isDigit)?.takeIf { it.length == 4 }.orEmpty()
        val referenceLine = lines.firstOrNull {
            it.text.contains("Transaction ID", true) ||
                it.text.contains("เลขที่รายการ") ||
                it.text.contains("เลขอ้างอิง")
        }
        val reference = referenceLine?.text?.substringAfter(":", "")?.replace(" ", "").orEmpty()
        val feeLabel = lines.firstOrNull {
            it.text.trim().equals("Fee", true) || it.text.contains("ค่าธรรมเนียม")
        }
        val fee =
            feeLabel?.let { label ->
                lines
                    .filter {
                        it.y >= label.y &&
                            it.y - label.y < 100 &&
                            kotlin.math.abs(it.x - label.x) < 100
                    }
                    .sortedBy { it.y }
                    .firstNotNullOfOrNull { line ->
                        moneyPattern.find(line.text)?.value?.let {
                            runCatching {
                                BigDecimal(it.replace(",", "")).movePointRight(2).longValueExact()
                            }
                                .getOrNull()
                        }
                    }
            } ?: 0
        val supported =
            text.contains("TRANSFER", true) &&
                text.contains("COMPLETED", true) &&
                accounts.size == 2 &&
                amountLabel != null &&
                reference.isNotEmpty()
        val numericConfidence =
            lines.filter { amounts(it.text).contains(amount) }.minOfOrNull { it.confidence } ?: 0f
        return Entry(
            amount = amount,
            payee =
                if (recipientLabel >= 0) lines.getOrNull(recipientLabel + 1)?.text.orEmpty()
                else recipientFromLayout,
            day = numericDate ?: englishDate ?: thaiDate ?: "",
            digest = digest,
            ocr = text,
            time = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]").find(text)?.value.orEmpty(),
            sender = nameBefore(accounts.firstOrNull()),
            senderTail = tail(accounts.firstOrNull()),
            recipientTail = tail(accounts.lastOrNull()),
            reference = reference,
            fee = fee,
            confidence = numericConfidence,
            supportedSlip = supported,
        )
    }
}

class SlipApp : Application() {
    val slipReader: SlipReader by lazy { OnnxSlipReader(this) }
    val repository by lazy { LedgerModel(this, EncryptedLedger(this), slipReader) }

    override fun onCreate() {
        super.onCreate()
        GalleryAccess.schedule(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND) slipReader.release()
    }
}

class LedgerModel(
    private val app: Application,
    private val storage: LedgerStore,
    private val reader: SlipReader,
) {
    private val scope =
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + Dispatchers.Main.immediate
        )
    private val mutex = kotlinx.coroutines.sync.Mutex()
    private val importMutex = kotlinx.coroutines.sync.Mutex()
    private var galleryJob: kotlinx.coroutines.Job? = null
    private val initialized = kotlinx.coroutines.CompletableDeferred<Unit>()

    private val mutable = MutableStateFlow(LedgerState())
    val state = mutable.asStateFlow()
    private val importing = MutableStateFlow(false)
    val isSaving = MutableStateFlow(false)
    val busy =
        kotlinx.coroutines.flow
            .combine(importing, isSaving) { a, b -> a || b }
            .stateIn(scope, kotlinx.coroutines.flow.SharingStarted.Eagerly, false)
    val message = MutableStateFlow("")
    var ready = false
        private set

    init {
        scope.launch {
            try {
                mutable.value =
                    withContext(Dispatchers.IO) {
                        storage.load().also { storage.pruneEvidence(it.entries) }
                    }
                ready = true
                initialized.complete(Unit)
            } catch (e: Exception) {
                message.value =
                    "Unable to open the ledger. Keep the existing data and contact the developer."
                initialized.completeExceptionally(e)
            }
        }
    }

    fun update(onSuccess: () -> Unit = {}, transform: (LedgerState) -> LedgerState) = scope.launch {
        if (!ready && !runCatching { initialized.await() }.isSuccess) return@launch
        mutex.lock()
        isSaving.value = true
        message.value = ""
        try {
            val next = transform(mutable.value)
            withContext(Dispatchers.IO) { storage.save(next) }
            mutable.value = next
            onSuccess()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            message.value =
                e.message?.takeIf { it.startsWith("Agent rule") }
                    ?: "Could not save. Check the details and available storage."
        } finally {
            isSaving.value = false
            mutex.unlock()
        }
    }

    fun save(
        entry: Entry,
        identityTail: String? = null,
        rememberCategory: Boolean = true,
        onSuccess: () -> Unit = {},
    ) =
        update(onSuccess) { s ->
            require(
                entry.amount in 1..999999999999L &&
                    entry.fee in 0..999999999999L &&
                    entry.payee.isNotBlank()
            )
            LocalDate.parse(entry.day)
            require(entry.category in categories)
            require(
                entry.digest.isEmpty() ||
                    s.entries.none { it.id != entry.id && it.digest == entry.digest }
            )
            if (s.entries.none { it.id == entry.id && it.confirmed }) {
                s.agents
                    .firstOrNull { it.name == entry.owner }
                    ?.let { policy ->
                        LocalAgent.violation(policy, entry, s)?.let { error("Agent rule · $it") }
                    }
            }
            val rules =
                if (entry.confirmed && rememberCategory)
                    s.merchantRules + (entry.payee.trim().lowercase() to entry.category)
                else s.merchantRules
            s.copy(
                entries = s.entries.filterNot { it.id == entry.id } + entry,
                merchantRules = rules,
                ownAccountTails =
                    if (identityTail != null && identityTail.matches(Regex("[0-9]{4}")))
                        s.ownAccountTails + identityTail
                    else s.ownAccountTails,
            )
        }

    fun submitAgent(agentName: String, entry: Entry, onSuccess: () -> Unit = {}) =
        update(onSuccess) { s ->
            val policy = s.agents.first { it.name == agentName }
            val candidate =
                entry.copy(owner = agentName, confirmed = !policy.requiresApproval(entry.amount))
            LocalAgent.violation(policy, candidate, s)?.let { error("Agent rule · $it") }
            require(candidate.amount > 0 && candidate.payee.isNotBlank())
            LocalDate.parse(candidate.day)
            s.copy(entries = s.entries + candidate)
        }

    private var lastDeleted: Entry? = null

    /** Deletes an entry and offers a one-tap undo through the message pill. */
    fun delete(id: String, onSuccess: () -> Unit = {}): kotlinx.coroutines.Job {
        val removed = mutable.value.entries.firstOrNull { it.id == id }
        return update({
            onSuccess()
            if (removed != null) {
                lastDeleted = removed
                message.value = "Deleted ${removed.payee}. Tap to undo."
            }
        }) { it.copy(entries = it.entries.filterNot { e -> e.id == id }) }
    }

    val canUndo: Boolean
        get() = lastDeleted != null && message.value.startsWith("Deleted ")

    fun undoDelete(): kotlinx.coroutines.Job? {
        val entry = lastDeleted ?: return null
        lastDeleted = null
        return update { s -> if (s.entries.any { it.id == entry.id }) s else s.copy(entries = s.entries + entry) }
    }

    fun backup(uri: Uri, password: String, restore: Boolean) {
        scope.launch {
            if (!restore && !ready && !runCatching { initialized.await() }.isSuccess) return@launch
            mutex.lock()
            isSaving.value = true
            try {
                val next =
                    withContext(Dispatchers.IO) {
                        val resolver = app.contentResolver
                        if (restore) {
                            val bytes =
                                resolver.openInputStream(uri)?.use { input ->
                                    val out = java.io.ByteArrayOutputStream()
                                    val buffer = ByteArray(8192)
                                    var total = 0
                                    while (true) {
                                        val n = input.read(buffer)
                                        if (n < 0) break
                                        total += n
                                        require(total <= 20 * 1024 * 1024)
                                        out.write(buffer, 0, n)
                                    }
                                    out.toByteArray()
                                } ?: error("Backup unavailable")
                            PortableBackup.decode(bytes, password).also { storage.save(it) }
                        } else {
                            val bytes = PortableBackup.encode(mutable.value, password)
                            resolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
                                ?: error("Output unavailable")
                            null
                        }
                    }
                if (next != null) {
                    mutable.value = next
                    ready = true
                }
                message.value =
                    if (restore) "Ledger restored."
                    else "Encrypted backup saved. Keep its password separate."
            } catch (e: Exception) {
                message.value =
                    "Could not complete this action. Check the password, file and available storage."
            } finally {
                isSaving.value = false
                mutex.unlock()
            }
        }
    }

    private suspend fun readImage(uri: Uri): Entry =
        withContext(Dispatchers.IO) {
            val resolver = app.contentResolver
            require(resolver.getType(uri)?.startsWith("image/") == true)
            val bytes =
                resolver.openInputStream(uri)?.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        total += n
                        require(total <= 25 * 1024 * 1024)
                        output.write(buffer, 0, n)
                    }
                    require(total > 0)
                    output.toByteArray()
                } ?: error("Image unavailable")
            val digest =
                MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
                    "%02x".format(it)
                }
            require(
                digest !in mutable.value.seenDigests &&
                    mutable.value.entries.none { it.digest == digest }
            ) {
                "duplicate"
            }
            val bitmap =
                ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes))
                ) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    require(info.size.width.toLong() * info.size.height <= 40_000_000)
                    val scale = minOf(1.0, 2400.0 / maxOf(info.size.width, info.size.height))
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
            try {
                MakeParser.parse(reader.read(bitmap), digest)
                    .also { entry -> if (entry.supportedSlip) storage.saveEvidence(digest, bytes) }
                    .let { entry -> entry.copy(evidence = if (entry.supportedSlip) digest else "") }
            } finally {
                bitmap.recycle()
            }
        }

    suspend fun evidence(entry: Entry): android.graphics.Bitmap? =
        withContext(Dispatchers.IO) {
            val bytes = storage.readEvidence(entry.evidence) ?: return@withContext null
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes))) {
                decoder,
                info,
                _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val scale = minOf(1.0, 1600.0 / maxOf(info.size.width, info.size.height))
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
        }

    fun import(uri: Uri) = scope.launch { importBatch { listOf(ImportCandidate(uri)) } }

    fun scanGallery(): kotlinx.coroutines.Job {
        galleryJob
            ?.takeIf { it.isActive }
            ?.let {
                return it
            }
        return scope.launch { syncGallery() }.also { galleryJob = it }
    }

    suspend fun syncGallery() = importBatch { GalleryAccess.candidates(app) }

    fun scanFolder(uri: Uri) = scope.launch {
        importBatch {
            val root = android.provider.DocumentsContract.getTreeDocumentId(uri)
            val children =
                android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(uri, root)
            val columns = arrayOf("document_id", "mime_type", "last_modified", "_size")
            val images = mutableListOf<ImportCandidate>()
            app.contentResolver.query(children, columns, null, null, null)?.use { c ->
                while (c.moveToNext()) if (c.getString(1)?.startsWith("image/") == true)
                    images.add(
                        ImportCandidate(
                            android.provider.DocumentsContract.buildDocumentUriUsingTree(
                                uri,
                                c.getString(0),
                            ),
                            "${c.getLong(2)}:${c.getLong(3)}",
                            true,
                        )
                    )
            } ?: error("Folder unavailable")
            images
        }
    }

    private suspend fun importBatch(list: () -> List<ImportCandidate>) {
        if (!ready && !runCatching { initialized.await() }.isSuccess) return
        importMutex.lock()
        importing.value = true
        var added = 0
        var skipped = 0
        var failed = 0
        try {
            val images = withContext(Dispatchers.IO) { list() }
            for (candidate in images) {
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                val key = candidate.uri.toString()
                if (
                    candidate.fingerprint.isNotEmpty() &&
                        mutable.value.scannedFiles[key] == candidate.fingerprint
                ) {
                    skipped++
                    continue
                }
                try {
                    val parsed = readImage(candidate.uri)
                    mutex.withLock {
                        val current = mutable.value
                        val sameTransaction =
                            current.entries.any { old ->
                                parsed.reference.isNotEmpty() &&
                                    old.reference == parsed.reference &&
                                    old.amount == parsed.amount &&
                                    old.day == parsed.day &&
                                    old.senderTail == parsed.senderTail &&
                                    old.recipientTail == parsed.recipientTail
                            }
                        val scans =
                            if (candidate.fingerprint.isEmpty()) current.scannedFiles
                            else current.scannedFiles + (key to candidate.fingerprint)
                        val seen = current.seenDigests + parsed.digest
                        val next =
                            if (
                                sameTransaction || (candidate.fromGallery && !parsed.supportedSlip)
                            ) {
                                current.copy(seenDigests = seen, scannedFiles = scans)
                            } else {
                                val entry = ImportPolicy.apply(parsed, current)
                                current.copy(
                                    entries = current.entries + entry,
                                    seenDigests = seen,
                                    scannedFiles = scans,
                                )
                            }
                        withContext(Dispatchers.IO) { storage.save(next) }
                        mutable.value = next
                        if (sameTransaction || (candidate.fromGallery && !parsed.supportedSlip))
                            skipped++
                        else added++
                    }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    if (e.message == "duplicate") {
                        mutex.withLock {
                            val current = mutable.value
                            if (candidate.fingerprint.isNotEmpty()) {
                                val next =
                                    current.copy(
                                        scannedFiles =
                                            current.scannedFiles + (key to candidate.fingerprint)
                                    )
                                withContext(Dispatchers.IO) { storage.save(next) }
                                mutable.value = next
                            }
                        }
                        skipped++
                    } else failed++
                }
                message.value = "Read $added · Skipped $skipped · Failed $failed"
            }
            message.value =
                when {
                    added > 0 || failed > 0 ->
                        "Added $added · Failed $failed · Open Transactions to review."
                    images.any { !it.fromGallery } -> "This slip has already been read."
                    else -> ""
                }
            app.getSharedPreferences("gallery-v1", Context.MODE_PRIVATE)
                .edit()
                .putLong("lastScan", System.currentTimeMillis())
                .apply()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            message.value = "Cannot read the album. Check Gallery access or reconnect the album."
        } finally {
            importing.value = false
            importMutex.unlock()
        }
    }
}
