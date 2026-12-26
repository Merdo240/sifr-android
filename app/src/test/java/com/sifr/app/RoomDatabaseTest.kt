package com.sifr.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.core.security.SoftwareIdentityKeyProvider
import com.sifr.app.core.utils.SystemTimeProvider
import com.sifr.app.data.local.database.SifrDatabase
import com.sifr.app.data.repository.RecordRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomDatabaseTest {

    private lateinit var database: SifrDatabase
    private lateinit var repository: RecordRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SifrDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RecordRepositoryImpl(
            database = database,
            recordDao = database.recordDao(),
            identityManager = DeviceIdentityManager(SoftwareIdentityKeyProvider()),
            timeProvider = SystemTimeProvider()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `crud search wildcard escape and tombstone work properly`() = runBlocking {
        val r1 = repository.addRecord("فاطمة سالم", "علي", "ملاحظة 100%").getOrThrow()
        repository.addRecord("مريم ناصر", "سالم", "ملاحظة عادية").getOrThrow()

        // Search treats LIKE wildcard literally
        val percentSearch = repository.searchActiveRecords("100%").first()
        assertEquals(1, percentSearch.size)
        assertEquals(r1.id, percentSearch[0].id)

        // Update increments revision
        val updated = repository.updateRecord(r1.id, "فاطمة سالم", "علي حسن", "تم التعديل").getOrThrow()
        assertEquals(2L, updated.revision)

        // Soft delete creates tombstone hidden from active queries but retained for sync
        repository.softDeleteRecord(r1.id).getOrThrow()
        val active = repository.observeActiveRecords().first()
        val allWithDeleted = repository.getAllIncludingDeleted()
        assertEquals(1, active.size)
        assertEquals(2, allWithDeleted.size)
        assertTrue(allWithDeleted.first { it.id == r1.id }.isDeleted)
    }
}
