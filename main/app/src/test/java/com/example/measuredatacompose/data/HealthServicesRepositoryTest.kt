package com.example.measuredatacompose.data

import android.content.Context
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.health.services.client.HealthServices
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class HealthServicesRepositoryTest {

    private val context = mockk<Context>(relaxed = true)
    private val vibrator = mockk<Vibrator>(relaxed = true)
    private lateinit var repository: HealthServicesRepository
    private val tempDir = File("build/tmp/tests")

    @Before
    fun setup() {
        // Mock static HealthServices to avoid initialization errors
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

        // Setup Files Directory
        if (!tempDir.exists()) tempDir.mkdirs()
        every { context.filesDir } returns tempDir

        repository = HealthServicesRepository(context)
    }

    @After
    fun tearDown() {
        unmockkAll()
        tempDir.deleteRecursively()
    }

    @Test
    fun `isHeartRateInAlertRange returns true for high heart rate`() {
        assertTrue(repository.isHeartRateInAlertRange(100.0, 70.0))
    }

    @Test
    fun `isHeartRateInAlertRange returns true for low heart rate`() {
        assertTrue(repository.isHeartRateInAlertRange(40.0, 70.0))
    }

    @Test
    fun `isHeartRateInAlertRange returns false for normal heart rate`() {
        assertFalse(repository.isHeartRateInAlertRange(80.0, 70.0))
    }

    @Test
    fun `safetyAlert triggers haptics and emits alert flow`() = runTest {
        val latestBpm = 95.0
        val averageBpm = 70.0
        val expectedMsg = "High HR Alert: 95.0 (Avg: 70)"

        // Start collecting BEFORE triggering the alert
        val alertDeferred = async { repository.alerts.first() }

        //repository.safetyAlert(latestBpm, averageBpm)

        // Verify haptics were triggered
        verify { vibrator.vibrate(any<VibrationEffect>()) }

        // Verify alert was added to queue
        assertTrue(repository.flushAlertQueue().contains(expectedMsg))

        // Verify flow emission
        assertEquals(expectedMsg, alertDeferred.await())
    }

    @Test
    fun `safetyAlert identifies low heart rate correctly`() = runTest {
        val latestBpm = 45.0
        val averageBpm = 70.0
        val expectedMsg = "Low HR Alert: 45.0 (Avg: 70)"

        // Start collecting BEFORE triggering the alert
        val alertDeferred = async { repository.alerts.first() }

        //repository.safetyAlert(latestBpm, averageBpm)

        assertEquals(expectedMsg, alertDeferred.await())
    }
}
