package com.softcode.irisadam

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.Telephony
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Contacts, call log, SMS and calendar. */
class PhoneData(private val ctx: Context) {

    data class Contact(val id: Long, val raw: Long, val name: String, val number: String)

    private fun need(p: String, what: String) {
        if (ctx.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) throw Exception("$what ki permission nahi hai. User ko bolo app mein Permissions OK kare.")
    }

    private val fmt = SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH)

    // ---------------------------------------------------------------- contacts

    fun contacts(name: String): List<Contact> {
        need(Manifest.permission.READ_CONTACTS, "Contacts")
        val out = ArrayList<Contact>()
        val uri = Uri.withAppendedPath(Phone.CONTENT_FILTER_URI, Uri.encode(name))
        ctx.contentResolver.query(
            uri, arrayOf(Phone.CONTACT_ID, Phone.RAW_CONTACT_ID, Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null
        )?.use { c ->
            while (c.moveToNext()) {
                out.add(Contact(c.getLong(0), c.getLong(1), c.getString(2) ?: "", c.getString(3) ?: ""))
            }
        }
        return out.filter { it.number.isNotBlank() }.distinctBy { it.number.filter { ch -> ch.isDigit() }.takeLast(10) }
    }

    fun nameForNumber(number: String): String? {
        if (ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        ctx.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0)
        }
        return null
    }

    fun addContact(name: String, number: String): String {
        need(Manifest.permission.WRITE_CONTACTS, "Contacts save karne")
        val ops = arrayListOf(
            ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build(),
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(ContactsContract.Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE)
                .withValue(StructuredName.DISPLAY_NAME, name)
                .build(),
            ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(ContactsContract.Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                .withValue(Phone.NUMBER, number)
                .withValue(Phone.TYPE, Phone.TYPE_MOBILE)
                .build()
        )
        ctx.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
        return "$name ($number) contact save ho gaya."
    }

    fun updateContact(c: Contact, newName: String, newNumber: String): String {
        need(Manifest.permission.WRITE_CONTACTS, "Contacts badalne")
        val ops = ArrayList<ContentProviderOperation>()
        if (newNumber.isNotBlank()) {
            ops.add(
                ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data.RAW_CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=? AND ${Phone.NUMBER}=?",
                        arrayOf(c.raw.toString(), Phone.CONTENT_ITEM_TYPE, c.number)
                    )
                    .withValue(Phone.NUMBER, newNumber)
                    .build()
            )
        }
        if (newName.isNotBlank()) {
            ops.add(
                ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data.RAW_CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?",
                        arrayOf(c.raw.toString(), StructuredName.CONTENT_ITEM_TYPE)
                    )
                    .withValue(StructuredName.DISPLAY_NAME, newName)
                    .withValue(StructuredName.GIVEN_NAME, newName)
                    .withValue(StructuredName.MIDDLE_NAME, null)
                    .withValue(StructuredName.FAMILY_NAME, null)
                    .build()
            )
        }
        if (ops.isEmpty()) return "Kya badalna hai, naam ya number?"
        ctx.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
        return "Contact update ho gaya."
    }

    fun deleteContact(c: Contact): String {
        need(Manifest.permission.WRITE_CONTACTS, "Contacts delete karne")
        val n = ctx.contentResolver.delete(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, c.id), null, null)
        return if (n > 0) "${c.name} contact delete ho gaya." else "Delete nahi hua."
    }

    // ---------------------------------------------------------------- call log

    fun callLog(kind: String, limit: Int): String {
        need(Manifest.permission.READ_CALL_LOG, "Call log")
        val sel = when (kind) {
            "missed" -> "${CallLog.Calls.TYPE}=${CallLog.Calls.MISSED_TYPE}"
            "incoming" -> "${CallLog.Calls.TYPE}=${CallLog.Calls.INCOMING_TYPE}"
            "outgoing" -> "${CallLog.Calls.TYPE}=${CallLog.Calls.OUTGOING_TYPE}"
            else -> null
        }
        val out = ArrayList<String>()
        ctx.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION),
            sel, null, "${CallLog.Calls.DATE} DESC"
        )?.use { c ->
            while (c.moveToNext() && out.size < limit) {
                val name = c.getString(0)?.ifBlank { null } ?: c.getString(1) ?: "?"
                val type = when (c.getInt(2)) {
                    CallLog.Calls.MISSED_TYPE -> "missed"
                    CallLog.Calls.INCOMING_TYPE -> "aayi"
                    CallLog.Calls.OUTGOING_TYPE -> "ki"
                    CallLog.Calls.REJECTED_TYPE -> "kaati"
                    else -> "call"
                }
                val dur = c.getLong(4)
                out.add("$name (${c.getString(1)}): $type, ${fmt.format(Date(c.getLong(3)))}" + if (dur > 0) ", ${dur / 60} min ${dur % 60} sec" else "")
            }
        }
        return if (out.isEmpty()) "Koi call nahi mili." else out.joinToString("\n")
    }

    fun missedToday(): Int {
        if (ctx.checkSelfPermission(Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) return -1
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }.timeInMillis
        ctx.contentResolver.query(
            CallLog.Calls.CONTENT_URI, arrayOf(CallLog.Calls._ID),
            "${CallLog.Calls.TYPE}=${CallLog.Calls.MISSED_TYPE} AND ${CallLog.Calls.DATE}>?", arrayOf(start.toString()), null
        )?.use { return it.count }
        return 0
    }

    // ---------------------------------------------------------------- sms

    private val otp = Regex("(?i)(otp|one[- ]time|verification code|passcode|\\bcode\\b.*\\d{4,8}|\\d{4,8}.*\\bcode\\b|पासवर्ड|ओटीपी)")

    fun readSms(from: String, limit: Int): String {
        need(Manifest.permission.READ_SMS, "SMS")
        val out = ArrayList<String>()
        val q = from.trim().lowercase()
        ctx.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
            null, null, "${Telephony.Sms.DATE} DESC"
        )?.use { c ->
            var scanned = 0
            while (c.moveToNext() && out.size < limit && scanned < 300) {
                scanned++
                val addr = c.getString(0) ?: ""
                val who = nameForNumber(addr) ?: addr
                if (q.isNotEmpty() && !who.lowercase().contains(q) && !addr.lowercase().contains(q)) continue
                var body = (c.getString(1) ?: "").replace('\n', ' ')
                if (otp.containsMatchIn(body)) body = "[OTP/code wala message, chhupa diya]"
                out.add("$who, ${fmt.format(Date(c.getLong(2)))}: ${body.take(220)}")
            }
        }
        return if (out.isEmpty()) "Koi SMS nahi mila." else out.joinToString("\n")
    }

    // ---------------------------------------------------------------- calendar

    fun events(dayStart: Long, days: Int): String {
        need(Manifest.permission.READ_CALENDAR, "Calendar")
        val b = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(b, dayStart)
        ContentUris.appendId(b, dayStart + days * 86_400_000L)
        val out = ArrayList<String>()
        val tf = SimpleDateFormat("EEE d MMM, h:mm a", Locale.ENGLISH)
        ctx.contentResolver.query(
            b.build(),
            arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.EVENT_LOCATION),
            null, null, "${CalendarContract.Instances.BEGIN} ASC"
        )?.use { c ->
            while (c.moveToNext() && out.size < 20) {
                val allDay = c.getInt(2) == 1
                val loc = c.getString(3)?.ifBlank { null }
                out.add((c.getString(0) ?: "(bina naam)") + ": " + (if (allDay) "poora din" else tf.format(Date(c.getLong(1)))) + (loc?.let { ", $it" } ?: ""))
            }
        }
        return if (out.isEmpty()) "Koi event nahi hai." else out.joinToString("\n")
    }

    fun addEvent(title: String, start: Long, minutes: Int): String {
        need(Manifest.permission.WRITE_CALENDAR, "Calendar")
        var calId = -1L
        ctx.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.IS_PRIMARY, CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL),
            "${CalendarContract.Calendars.VISIBLE}=1", null, null
        )?.use { c ->
            while (c.moveToNext()) {
                if (c.getInt(2) < CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR) continue
                if (calId < 0 || c.getInt(1) == 1) calId = c.getLong(0)
            }
        }
        if (calId < 0) return "Phone mein koi calendar account nahi mila."
        val v = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calId)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DTSTART, start)
            put(CalendarContract.Events.DTEND, start + minutes * 60_000L)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        }
        ctx.contentResolver.insert(CalendarContract.Events.CONTENT_URI, v) ?: return "Event save nahi hua."
        return "Calendar mein '$title' ${SimpleDateFormat("EEE d MMM, h:mm a", Locale.ENGLISH).format(Date(start))} par jod diya."
    }

    fun todayCount(): Int {
        if (ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return -1
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }.timeInMillis
        val b = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(b, start)
        ContentUris.appendId(b, start + 86_400_000L)
        ctx.contentResolver.query(b.build(), arrayOf(CalendarContract.Instances._ID), null, null, null)?.use { return it.count }
        return 0
    }
}
