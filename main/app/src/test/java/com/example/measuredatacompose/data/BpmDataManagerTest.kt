package com.example.measuredatacompose.data

import android.content.Context
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.DataTypeAvailability
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class BpmDataManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val vibrator = mockk<Vibrator>(relaxed = true)
    private lateinit var bpmDataManager: BpmDataManager
    private lateinit var repository: HealthServicesRepository
    private val context = mockk<Context>(relaxed = true)

    private val tempDir = File("build/tmp/tests")

    @Before
    fun setUp() {
        mockkStatic(HealthServices::class)
        every { HealthServices.getClient(any()) } returns mockk(relaxed = true)

        // mock static VibrationEffect to prevent "Method not mocked" errors
        mockkStatic(VibrationEffect::class)
        every { VibrationEffect.createOneShot(any(), any()) } returns mockk(relaxed = true)

        // Mock static RingtoneManager
        mockkStatic(RingtoneManager::class)
        every { RingtoneManager.getDefaultUri(any()) } returns mockk<Uri>(relaxed = true)

        // Mock static MediaPlayer
        mockkStatic(MediaPlayer::class)
        every { MediaPlayer.create(any(), any<Uri>()) } returns mockk(relaxed = true)

        // Setup Vibrator mock
        every { context.getSystemService(Vibrator::class.java) } returns vibrator

        if (!tempDir.exists()) tempDir.mkdirs()
        every { context.filesDir } returns tempDir

        repository = HealthServicesRepository(context = context)
        bpmDataManager = BpmDataManager(context.filesDir, repository)
    }
    @After
    fun tearDown() {
        unmockkAll()
        tempDir.deleteRecursively()
    }

    @Test
    fun trackDailyBPMAverage_calculatesCorrectAverage() {
        val bpms = listOf(
            Bpm(value = 70.0, timestamp = Instant.now(), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 80.0, timestamp = Instant.now(), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 90.0, timestamp = Instant.now(), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true)
        )

        bpmDataManager.trackDailyBPMAverage(bpms)

        assertEquals(80.0, bpmDataManager.dailyAverage!!, 0.01)
    }

    @Test
    fun trackDailyBPMAverage_ignoresInaccurateData() {
        val bpms = listOf(
            Bpm(value = 70.0, timestamp = Instant.now(), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 200.0, timestamp = Instant.now(), availability = DataTypeAvailability.ACQUIRING, isAccurate = false, canRecord = true)
        )

        bpmDataManager.trackDailyBPMAverage(bpms)

        assertEquals(70.0, bpmDataManager.dailyAverage!!, 0.01)
    }

    @Test
    fun trackHighImpactActivity_detectsHighImpact() {
        val start = Instant.now()
        val bpms = listOf(
            Bpm(value = 150.0, timestamp = start, availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 155.0, timestamp = start.plusSeconds(2), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 120.0, timestamp = start.plusSeconds(4), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 125.0, timestamp = start.plusSeconds(6), availability = DataTypeAvailability.ACQUIRING, isAccurate = false, canRecord = true),
            Bpm(value = 130.0, timestamp = start.plusSeconds(8), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
            Bpm(value = 155.0, timestamp = start.plusSeconds(10), availability = DataTypeAvailability.AVAILABLE, isAccurate = true, canRecord = true),
        )

        bpmDataManager.trackHighImpactActivity(bpms)

        assertEquals(4, bpmDataManager.totalDailyHIDuration.seconds)
        assertEquals(2, bpmDataManager.burstHIDuration.seconds)
    }
}
