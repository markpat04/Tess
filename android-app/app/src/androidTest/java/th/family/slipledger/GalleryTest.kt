package th.family.slipledger

import android.Manifest
import android.content.ContentValues
import android.os.Build
import android.provider.MediaStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GalleryTest {
    @Test
    @PrivateFixtureTest
    fun permittedAlbumReadsPrivateSlipAndSkipsSecondScan() = runBlocking {
        assumeTrue(
            "Gallery fixture writes are restricted to the emulator",
            Build.MODEL.startsWith("sdk_"),
        )
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val bytes =
            runCatching {
                    instrumentation.context.assets.open("private/make-slip.jpg").use {
                        it.readBytes()
                    }
                }
                .getOrNull()
        assumeTrue(bytes != null)
        val expected =
            org.json.JSONObject(
                instrumentation.context.assets.open("private/expected.json").bufferedReader().use {
                    it.readText()
                }
            )
        instrumentation.uiAutomation.grantRuntimePermission(
            context.packageName,
            Manifest.permission.READ_MEDIA_IMAGES,
        )
        assertTrue(GalleryAccess.granted(context))
        val repo = (context.applicationContext as SlipApp).repository
        withTimeout(20000) { while (!repo.ready) delay(25) }
        val original = repo.state.value
        val prefs = context.getSharedPreferences("gallery-v1", 0)
        val oldPrefs = prefs.all.toMap()
        val resolver = context.contentResolver
        val values =
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "make-private-test.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FamilySlipTest")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
        try {
            resolver.openOutputStream(uri)!!.use { it.write(bytes!!) }
            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                null,
                null,
            )
            val bucket =
                resolver
                    .query(uri, arrayOf(MediaStore.Images.Media.BUCKET_ID), null, null, null)!!
                    .use {
                        it.moveToFirst()
                        it.getString(0)
                    }
            repo.update { LedgerState() }.join()
            GalleryAccess.select(context, setOf(bucket))
            withTimeout(60000) { repo.syncGallery() }
            val entry = repo.state.value.entries.single()
            assertEquals(expected.getLong("amount"), entry.amount)
            assertEquals(expected.getString("day"), entry.day)
            assertTrue(entry.supportedSlip)
            assertFalse(entry.confirmed)
            assertNotNull(repo.evidence(entry))
            withTimeout(30000) { repo.syncGallery() }
            assertEquals(1, repo.state.value.entries.size)
            repo.delete(entry.id).join()
            repo.syncGallery()
            assertTrue(repo.state.value.entries.isEmpty())
            val permissions =
                context.packageManager
                    .getPackageInfo(
                        context.packageName,
                        android.content.pm.PackageManager.GET_PERMISSIONS,
                    )
                    .requestedPermissions
                    .orEmpty()
            assertFalse(Manifest.permission.INTERNET in permissions)
            assertFalse(Manifest.permission.MANAGE_EXTERNAL_STORAGE in permissions)
        } finally {
            GalleryAccess.disable(context)
            resolver.delete(uri, null, null)
            repo.update { original }.join()
            val edit = prefs.edit().clear()
            oldPrefs.forEach { (key, value) ->
                when (value) {
                    is String -> edit.putString(key, value)
                    is Boolean -> edit.putBoolean(key, value)
                    is Long -> edit.putLong(key, value)
                    is Int -> edit.putInt(key, value)
                    is Set<*> -> edit.putStringSet(key, value.filterIsInstance<String>().toSet())
                }
            }
            edit.commit()
        }
    }

    @Test
    fun automaticConfirmationRequiresExplicitIdentityAndQuality() {
        val parsed =
            Entry(
                amount = 10000,
                payee = "ร้านทดสอบ",
                day = "2026-12-10",
                sender = "ผู้โอน",
                senderTail = "1234",
                recipientTail = "5678",
                confidence = .99f,
                supportedSlip = true,
            )
        val state =
            LedgerState(
                autoConfirm = true,
                ownAccountTails = setOf("1234"),
                merchantRules = mapOf("ร้านทดสอบ" to "Food"),
            )
        val outgoing = ImportPolicy.apply(parsed, state)
        assertTrue(outgoing.confirmed)
        assertEquals("Expense", outgoing.kind)
        assertEquals("Food", outgoing.category)
        assertFalse(ImportPolicy.apply(parsed, state.copy(autoConfirm = false)).confirmed)
        assertFalse(ImportPolicy.apply(parsed.copy(confidence = .8f), state).confirmed)
        assertFalse(ImportPolicy.apply(parsed, state.copy(ownAccountTails = emptySet())).confirmed)
        assertEquals(
            "Transfer",
            ImportPolicy.apply(parsed, state.copy(ownAccountTails = setOf("1234", "5678"))).kind,
        )
        val income = ImportPolicy.apply(parsed, state.copy(ownAccountTails = setOf("5678")))
        assertEquals("Income", income.kind)
        assertEquals("ผู้โอน", income.payee)
    }
}
