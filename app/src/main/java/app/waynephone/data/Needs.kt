package app.waynephone.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Permissions WayneUI relies on that Android (or a tap in Settings) can take away later.
 * Each missing one shows as a home alert, first in line, because without it the home screen
 * quietly shows less than it should. Alarm permissions are watched separately ([AlarmHealth]).
 */
enum class Need(val alert: String, val title: String) {
    MESSAGES("New messages aren't showing", "New messages"),
    CALLS("Calls need permission again", "Calls"),
    CALENDAR("Calendar needs permission again", "Calendar"),
}

object Needs {
    /** Missing ones, most serious first. [calendarOn]: the calendar is turned on in Setup. */
    fun missing(c: Context, calendarOn: Boolean): List<Need> = buildList {
        if (UnreadStore.blind(c)) add(Need.MESSAGES)
        if (permissions(Need.CALLS).any { !granted(c, it) }) add(Need.CALLS)
        if (calendarOn && !granted(c, Manifest.permission.READ_CALENDAR)) add(Need.CALENDAR)
    }

    /** The runtime permissions a [Need] asks for again (none for notification access, a settings page). */
    fun permissions(n: Need): Array<String> = when (n) {
        Need.MESSAGES -> emptyArray()
        Need.CALLS -> arrayOf(Manifest.permission.READ_CALL_LOG, Manifest.permission.CALL_PHONE, Manifest.permission.READ_CONTACTS)
        Need.CALENDAR -> arrayOf(Manifest.permission.READ_CALENDAR)
    }

    fun granted(c: Context, p: String) = c.checkSelfPermission(p) == android.content.pm.PackageManager.PERMISSION_GRANTED

    /** WayneUI's App info page, where a permission Android won't ask for again is turned back on. */
    fun appInfo(c: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", c.packageName, null))
}
