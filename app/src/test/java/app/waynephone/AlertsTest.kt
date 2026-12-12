package app.waynephone

import android.media.AudioManager
import app.waynephone.data.PhoneStatus
import app.waynephone.data.Watch
import app.waynephone.data.alerts
import org.junit.Assert.assertEquals
import org.junit.Test

class AlertsTest {
    private val fine = PhoneStatus(
        wifiOn = true, wifiConnected = true, internetVia = "Wi-Fi", ringerOn = true,
        ringerMode = AudioManager.RINGER_MODE_NORMAL, mobileDataOn = true, dndOn = false, airplaneOn = false,
    )
    private val all = Watch.entries.toSet()

    @Test fun nothingWhenAllAsExpected() = assertEquals(emptyList<String>(), fine.alerts(all))

    @Test fun ringerAndWifi() = assertEquals(
        listOf("Ringer is on vibrate", "Wi-Fi is off"),
        fine.copy(ringerOn = false, ringerMode = AudioManager.RINGER_MODE_VIBRATE, wifiOn = false).alerts(all),
    )

    @Test fun airplaneHidesWifiAndData() = assertEquals(
        listOf("Airplane mode is on"),
        fine.copy(airplaneOn = true, wifiOn = false, mobileDataOn = false).alerts(all),
    )

    @Test fun doNotDisturbEvenWithRingerOn() = assertEquals(
        listOf("Do Not Disturb is on"),
        fine.copy(dndOn = true).alerts(all),
    )

    @Test fun unwatchedIsIgnored() = assertEquals(
        emptyList<String>(),
        fine.copy(wifiOn = false).alerts(all - Watch.WIFI),
    )
}
