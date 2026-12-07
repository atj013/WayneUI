package app.waynephone

import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import app.waynephone.data.AlarmDays
import app.waynephone.data.AlarmMath
import app.waynephone.data.AlarmStore
import app.waynephone.data.RingService
import app.waynephone.data.WayneAlarm
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/** Wayne's alarms ring through Android's real alarm path, over a locked, dark screen. */
@RunWith(AndroidJUnit4::class)
class AlarmRingTest : WayneTest() {
    private val tablets = WayneAlarm(0, 8, 0, "Morning tablets", AlarmDays.EVERY_DAY, true)

    /** Saves [tablets] and has it ring a few seconds from now (as a snooze would). */
    private fun ringSoon() {
        // The Stop page comes through a full-screen notification.
        shell("pm grant ${ctx.packageName} android.permission.POST_NOTIFICATIONS")
        AlarmStore.save(ctx, tablets)
        AlarmStore.setSnooze(ctx, 0, System.currentTimeMillis() + 4_000)
    }

    @Test
    fun scheduledWithAndroid() {
        AlarmStore.save(ctx, tablets)
        val am = ctx.getSystemService(android.app.AlarmManager::class.java)
        assertEquals(AlarmMath.next(tablets, ZonedDateTime.now()).toInstant().toEpochMilli(), am.nextAlarmClock?.triggerTime)
        AlarmStore.save(ctx, tablets.copy(on = false))
        assertNull(am.nextAlarmClock)
    }

    @Test
    fun ringsOverTheLockScreenAndStops() {
        shell("input keyevent KEYCODE_SLEEP")
        Thread.sleep(1_500)
        ringSoon()
        assertTrue("Stop page", device.wait(Until.hasObject(By.text("Stop")), 20_000))
        assertTrue(device.hasObject(By.text("Morning tablets")))
        assertTrue("screen on", device.isScreenOn)
        device.findObject(By.text("Stop")).click()
        assertTrue(device.wait(Until.gone(By.text("Snooze 10 min")), 10_000))
        assertNull(RingService.ringing.value)
        // Tomorrow's ring is back with Android.
        val am = ctx.getSystemService(android.app.AlarmManager::class.java)
        assertEquals(AlarmMath.next(tablets, ZonedDateTime.now()).toInstant().toEpochMilli(), am.nextAlarmClock?.triggerTime)
    }

    @Test
    fun snoozeRingsAgainInTenMinutes() {
        ringSoon()
        assertTrue(device.wait(Until.hasObject(By.text("Snooze 10 min")), 20_000))
        device.findObject(By.text("Snooze 10 min")).click()
        assertTrue(device.wait(Until.gone(By.text("Stop")), 10_000))
        val left = AlarmStore.snoozeUntil(ctx, 0) - System.currentTimeMillis()
        assertTrue("snoozed for ~10 min, was $left ms", left in 9 * 60_000L..10 * 60_000L)
    }
}
