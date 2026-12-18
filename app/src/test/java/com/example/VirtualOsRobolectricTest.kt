package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ContactEntity
import com.example.data.NoteEntity
import com.example.data.PreferencesRepository
import com.example.data.VirtualOsDatabase
import com.example.data.VirtualOsRepository
import com.example.system.SecurityUtils
import com.example.system.VirtualizationEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VirtualOsRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: VirtualOsDatabase
    private lateinit var repo: VirtualOsRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VirtualOsDatabase::class.java)
            .addMigrations(VirtualOsDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        repo = VirtualOsRepository(context, db.dao(), PreferencesRepository(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches Virtual 17`() {
        assertEquals("Virtual 17", context.getString(R.string.app_name))
    }

    @Test
    fun `pbkdf2 pin hashing verifies correctly and rejects wrong pins`() {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashSecret("4829", salt)
        assertNotEquals("4829", hash)
        assertTrue(SecurityUtils.verifySecret("4829", hash, salt))
        assertFalse(SecurityUtils.verifySecret("0000", hash, salt))
    }

    @Test
    fun `avf probe returns truthful non-empty capability report`() {
        val report = VirtualizationEngine.probe(context)
        assertTrue(report.activeExecutionMode.isNotBlank())
        assertTrue(report.summaryReason.isNotBlank())
        assertEquals(37, report.targetSdkInt)
    }

    @Test
    fun `virtual devices remain strictly isolated with activity logs and sync queue`() = runTest {
        val dev1 = repo.createDevice("Personal", "aurora", "1080×2400 (FHD+)", 8192)
        val dev2 = repo.createDevice("Work", "obsidian", "1080×2400 (FHD+)", 8192)

        repo.saveNote(NoteEntity(deviceId = dev1.id, title = "Home Note", content = "Private"), online = false)
        repo.saveContact(ContactEntity(deviceId = dev2.id, name = "Alice Work", phone = "5551234"), online = false)

        val dev1Notes = repo.observeNotes(dev1.id).first()
        val dev2Notes = repo.observeNotes(dev2.id).first()
        assertEquals(1, dev1Notes.size)
        assertEquals("PENDING", dev1Notes.first().syncStatus)
        assertEquals(0, dev2Notes.size)

        val dev1Contacts = repo.observeContacts(dev1.id).first()
        val dev2Contacts = repo.observeContacts(dev2.id).first()
        assertEquals(0, dev1Contacts.size)
        assertEquals(1, dev2Contacts.size)

        val logs1 = repo.observeActivityLogs(dev1.id).first()
        assertTrue(logs1.any { it.action.contains("Note saved") })

        val flushed = repo.flushSyncQueue(dev1.id)
        assertEquals(1, flushed)
        assertEquals("SYNCED", repo.observeNotes(dev1.id).first().first().syncStatus)
    }

    @Test
    fun `json backup and restore round trip survives factory reset atomically`() = runTest {
        val dev = repo.createDevice("Backup Test", "solstice", "720×1600 (HD+)", 4096)
        repo.saveNote(NoteEntity(deviceId = dev.id, title = "Saved Idea", content = "Persistent"), online = true)
        val snap = repo.createBackup(dev, "Test Snap")

        repo.factoryResetDevice(dev)
        assertEquals(0, repo.observeNotes(dev.id).first().size)

        assertTrue(repo.restoreBackup(snap))
        val restored = repo.observeNotes(dev.id).first()
        assertEquals(1, restored.size)
        assertEquals("Saved Idea", restored.first().title)
    }

    @Test
    fun `sqlite diagnostics reports schema v2 and accurate row counts`() = runTest {
        val dev = repo.createDevice("Diag Device", "aurora", "1080×2400 (FHD+)", 8192)
        repo.saveNote(NoteEntity(deviceId = dev.id, title = "Count Me", content = "SQLite3"), online = true)
        val diag = repo.getSqliteDiagnostics(dev.id)
        assertNotNull(diag)
        assertEquals(2, diag.schemaVersion)
        assertEquals(1, diag.noteCount)
        assertTrue(diag.appCount >= 15)
        assertTrue(diag.activityCount >= 1)
    }
}
