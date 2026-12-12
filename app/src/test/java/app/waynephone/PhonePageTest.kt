package app.waynephone

import android.provider.CallLog
import app.waynephone.data.Calls
import app.waynephone.data.Contact
import app.waynephone.data.Favorite
import app.waynephone.data.Unread
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class PhonePageTest {
    private val zone = ZoneId.of("America/New_York")
    private fun at(d: Int, h: Int, m: Int = 0) = LocalDateTime.of(2026, 11, d, h, m).atZone(zone).toInstant().toEpochMilli()
    private val now = at(29, 14, 30) // Sunday

    @Test fun oldDialerTileBecomesThePhonePage() {
        val tiles = listOf(
            Tile("phone", "Phone", TileKind.APP, listOf("dialer"), TileIcon.PHONE, TileColor.GREEN),
            Tile("cam", "Camera", TileKind.APP, listOf("camera"), TileIcon.CAMERA, TileColor.ORANGE),
            Tile("m", "Messaging", TileKind.FOLDER, listOf("dialer", "sms"), TileIcon.CHAT, TileColor.BLUE),
        )
        val out = Defaults.usePhonePage(tiles) { it == "dialer" }
        assertEquals(listOf(TileKind.PHONE, TileKind.APP, TileKind.FOLDER), out.map { it.kind })
    }

    @Test fun favoritesRoundTripAndStopAtSix() {
        val favs = (1..8).map { Favorite("P$it", "555-000$it") }
        assertEquals(favs.take(6), Calls.decode(Calls.encode(favs)))
        assertEquals(emptyList<Favorite>(), Calls.decode("not json"))
    }

    @Test fun recentCallLines() {
        assertEquals("Missed call, 10:42 AM", Calls.describe(CallLog.Calls.MISSED_TYPE, at(29, 10, 42), now, zone))
        assertEquals("Called you, yesterday", Calls.describe(CallLog.Calls.INCOMING_TYPE, at(28, 9), now, zone))
        assertEquals("You called, Tuesday", Calls.describe(CallLog.Calls.OUTGOING_TYPE, at(24, 9), now, zone))
        assertEquals("You called, Nov 2", Calls.describe(CallLog.Calls.OUTGOING_TYPE, at(2, 9), now, zone))
    }

    @Test fun callLogMissedCallsFillInWhatNotificationsMissed() {
        val note = Unread("n", "dialer", "Linda", "", 5, missedCall = true, open = null, number = "+1 (410) 555-0101")
        val msg = Unread("m", "sms", "Jen", "hi", 4, missedCall = false, open = null)
        val log = listOf(
            Unread("calllog|1", "dialer", "Linda Smith", "", 5, missedCall = true, open = null, number = "4105550101"),
            Unread("calllog|2", "dialer", "Jen", "", 3, missedCall = true, open = null, number = "4105550202"),
        )
        assertEquals(listOf("n", "m", "calllog|2"), Calls.mergeMissed(listOf(note, msg), log).map { it.key })
    }

    @Test fun contactsAreFiledByFirstLetter() {
        assertEquals('M', Calls.letterOf("margaret Wu"))
        assertEquals('E', Calls.letterOf("Élodie"))
        assertEquals('#', Calls.letterOf("+1 555 0100"))
        assertEquals('#', Calls.letterOf("  "))
        val sorted = Calls.sortContacts(listOf(Contact("bob", "1"), Contact("Alice", "2"), Contact("Carl", "3")))
        assertEquals(listOf("Alice", "bob", "Carl"), sorted.map { it.name })
    }

    @Test fun whatsAppIdsMatchPhoneNumbers() {
        // WhatsApp's contact row holds "15551234567@s.whatsapp.net"; the favorite may be saved any way.
        assertEquals(Calls.lastDigits("15551234567"), Calls.lastDigits("+1 (555) 123-4567"))
        assertEquals(Calls.lastDigits("15551234567"), Calls.lastDigits("555-123-4567"))
        assertEquals(null, Calls.lastDigits("911"))
        assertEquals(null, Calls.lastDigits(null))
    }
}
