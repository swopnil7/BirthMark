package io.github.swopnil.birthmark.core.data.contacts

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ContactSummary(
    val id: Long,
    val lookupKey: String?,
    val displayName: String,
)

data class ContactDetails(
    val summary: ContactSummary,
    val birthday: ContactBirthday?,
)

data class ContactPhone(
    val number: String,
    val normalizedNumber: String?,
) {
    val key: String
        get() = normalizedNumber ?: number
}

data class LinkedContact(
    val id: Long,
    val name: String,
    val phones: List<ContactPhone>,
    val birthday: ContactBirthday?,
)

data class ContactBirthdayEntry(
    val contactId: Long,
    val lookupKey: String?,
    val displayName: String,
    val birthday: ContactBirthday,
)

class ContactRepository(
    context: Context,
) {
    private val resolver: ContentResolver = context.applicationContext.contentResolver

    suspend fun searchContacts(query: String, limit: Int = 80): List<ContactSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = if (query.isBlank()) {
                    ContactsContract.Contacts.CONTENT_URI
                } else {
                    ContactsContract.Contacts.CONTENT_FILTER_URI
                        .buildUpon()
                        .appendPath(query.trim())
                        .build()
                }
                val projection = arrayOf(
                    ContactsContract.Contacts._ID,
                    ContactsContract.Contacts.DISPLAY_NAME,
                    ContactsContract.Contacts.LOOKUP_KEY,
                )
                resolver.query(
                    uri,
                    projection,
                    null,
                    null,
                    "${ContactsContract.Contacts.DISPLAY_NAME} COLLATE LOCALIZED ASC",
                )?.use { cursor ->
                    val idIndex = cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
                    val nameIndex = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME)
                    val lookupIndex = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY)
                    buildList {
                        while (cursor.moveToNext() && size < limit) {
                            val name = cursor.getString(nameIndex)?.trim().orEmpty()
                            if (name.isEmpty()) continue
                            add(
                                ContactSummary(
                                    id = cursor.getLong(idIndex),
                                    lookupKey = cursor.getString(lookupIndex),
                                    displayName = name,
                                ),
                            )
                        }
                    }
                }.orEmpty()
            }.getOrDefault(emptyList())
        }

    suspend fun getLinkedContact(contactId: Long): LinkedContact? = withContext(Dispatchers.IO) {
        val summary = getContactSummary(contactId) ?: return@withContext null
        LinkedContact(
            id = contactId,
            name = summary.displayName,
            phones = getPhoneNumbers(contactId),
            birthday = getContactBirthday(contactId),
        )
    }

    suspend fun saveBirthday(
        contactId: Long,
        birthday: ContactBirthday,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existingBirthday = getContactBirthday(contactId)
            val value = birthday.toContactStorageValue(existingBirthday?.year)
            val birthdayRows = getBirthdayRowIds(contactId)

            if (birthdayRows.isNotEmpty()) {
                var updated = false
                var lastError: Exception? = null
                for (rowId in birthdayRows) {
                    try {
                        val values = ContentValues().apply {
                            put(Event.START_DATE, value)
                        }
                        val count = resolver.update(
                            Data.CONTENT_URI,
                            values,
                            "${Data._ID} = ?",
                            arrayOf(rowId.toString()),
                        )
                        if (count > 0) {
                            updated = true
                            break
                        }
                    } catch (error: Exception) {
                        lastError = error
                    }
                }
                if (!updated) {
                    throw lastError ?: IllegalStateException("Could not update contact")
                }
            } else {
                val rawContactIds = getRawContactIds(contactId)
                if (rawContactIds.isEmpty()) {
                    throw IllegalStateException("Contact is read-only")
                }
                var inserted = false
                var lastError: Exception? = null
                for (rawContactId in rawContactIds) {
                    try {
                        val values = ContentValues().apply {
                            put(Data.RAW_CONTACT_ID, rawContactId)
                            put(Data.MIMETYPE, Event.CONTENT_ITEM_TYPE)
                            put(Event.TYPE, Event.TYPE_BIRTHDAY)
                            put(Event.START_DATE, value)
                        }
                        if (resolver.insert(Data.CONTENT_URI, values) != null) {
                            inserted = true
                            break
                        }
                    } catch (error: Exception) {
                        lastError = error
                    }
                }
                if (!inserted) {
                    throw lastError ?: IllegalStateException("Could not update contact")
                }
            }
        }
    }

    suspend fun getContact(contactId: Long): ContactDetails? = withContext(Dispatchers.IO) {
        val summary = getContactSummary(contactId) ?: return@withContext null
        ContactDetails(
            summary = summary,
            birthday = getContactBirthday(contactId),
        )
    }

    suspend fun getContactSummary(contactId: Long): ContactSummary? = withContext(Dispatchers.IO) {
        runCatching {
            resolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(
                    ContactsContract.Contacts._ID,
                    ContactsContract.Contacts.DISPLAY_NAME,
                    ContactsContract.Contacts.LOOKUP_KEY,
                ),
                "${ContactsContract.Contacts._ID} = ?",
                arrayOf(contactId.toString()),
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                ContactSummary(
                    id = cursor.getLong(
                        cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID),
                    ),
                    lookupKey = cursor.getString(
                        cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY),
                    ),
                    displayName = cursor.getString(
                        cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME),
                    )?.trim().orEmpty(),
                )
            }
        }.getOrNull()
    }

    suspend fun getBirthdayContacts(): List<ContactBirthdayEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val birthdayByContact = mutableMapOf<Long, ContactBirthday>()
            val contactById = mutableMapOf<Long, ContactSummary>()
            resolver.query(
                Data.CONTENT_URI,
                arrayOf(
                    Data.CONTACT_ID,
                    Event.START_DATE,
                    ContactsContract.Contacts.DISPLAY_NAME,
                    ContactsContract.Contacts.LOOKUP_KEY,
                ),
                "${Data.MIMETYPE} = ? AND ${Event.TYPE} = ?",
                arrayOf(Event.CONTENT_ITEM_TYPE, Event.TYPE_BIRTHDAY.toString()),
                null,
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(Data.CONTACT_ID)
                val dateIndex = cursor.getColumnIndexOrThrow(Event.START_DATE)
                val nameIndex = cursor.getColumnIndexOrThrow(
                    ContactsContract.Contacts.DISPLAY_NAME,
                )
                val lookupIndex = cursor.getColumnIndexOrThrow(
                    ContactsContract.Contacts.LOOKUP_KEY,
                )
                while (cursor.moveToNext()) {
                    val contactId = cursor.getLong(idIndex)
                    val displayName = cursor.getString(nameIndex)?.trim().orEmpty()
                    if (displayName.isNotEmpty() && contactId !in contactById) {
                        contactById[contactId] = ContactSummary(
                            id = contactId,
                            lookupKey = cursor.getString(lookupIndex),
                            displayName = displayName,
                        )
                    }
                    val birthday = ContactBirthdayParser.parse(cursor.getString(dateIndex))
                    if (birthday != null && contactId !in birthdayByContact) {
                        birthdayByContact[contactId] = birthday
                    }
                }
            }
            birthdayByContact.mapNotNull { (contactId, birthday) ->
                val contact = contactById[contactId] ?: return@mapNotNull null
                ContactBirthdayEntry(
                    contactId = contact.id,
                    lookupKey = contact.lookupKey,
                    displayName = contact.displayName,
                    birthday = birthday,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun getPhoneNumbers(contactId: Long): List<ContactPhone> = runCatching {
        resolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.NUMBER, Phone.NORMALIZED_NUMBER),
            "${Phone.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            null,
        )?.use { cursor ->
            val numberIndex = cursor.getColumnIndexOrThrow(Phone.NUMBER)
            val normalizedIndex = cursor.getColumnIndexOrThrow(Phone.NORMALIZED_NUMBER)
            val seen = mutableSetOf<String>()
            buildList {
                while (cursor.moveToNext()) {
                    val number = cursor.getString(numberIndex)?.trim().orEmpty()
                    if (number.isEmpty()) continue
                    val normalized = cursor.getString(normalizedIndex)?.trim()?.takeIf { it.isNotEmpty() }
                    val key = normalized ?: number.filter { it.isDigit() || it == '+' }
                    if (!seen.add(key)) continue
                    add(ContactPhone(number = number, normalizedNumber = normalized))
                }
            }
        }.orEmpty()
    }.getOrDefault(emptyList())

    private fun getBirthdayRowIds(contactId: Long): List<Long> = runCatching {
        resolver.query(
            Data.CONTENT_URI,
            arrayOf(Data._ID),
            "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} = ? AND ${Event.TYPE} = ?",
            arrayOf(
                contactId.toString(),
                Event.CONTENT_ITEM_TYPE,
                Event.TYPE_BIRTHDAY.toString(),
            ),
            null,
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(Data._ID)
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.getLong(idIndex))
                }
            }
        }.orEmpty()
    }.getOrDefault(emptyList())

    private fun getRawContactIds(contactId: Long): List<Long> = runCatching {
        resolver.query(
            RawContacts.CONTENT_URI,
            arrayOf(RawContacts._ID),
            "${RawContacts.CONTACT_ID} = ? AND ${RawContacts.DELETED} = 0",
            arrayOf(contactId.toString()),
            null,
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(RawContacts._ID)
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.getLong(idIndex))
                }
            }
        }.orEmpty()
    }.getOrDefault(emptyList())

    private fun ContactBirthday.toContactStorageValue(preserveYear: Int?): String {
        val resolvedYear = year ?: preserveYear
        return if (resolvedYear != null) {
            String.format(Locale.US, "%04d-%02d-%02d", resolvedYear, month, day)
        } else {
            String.format(Locale.US, "--%02d-%02d", month, day)
        }
    }

    private fun getContactBirthday(contactId: Long): ContactBirthday? = runCatching {
        resolver.query(
            Data.CONTENT_URI,
            arrayOf(Event.START_DATE),
            "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} = ? AND ${Event.TYPE} = ?",
            arrayOf(
                contactId.toString(),
                Event.CONTENT_ITEM_TYPE,
                Event.TYPE_BIRTHDAY.toString(),
            ),
            null,
        )?.use { cursor ->
            val dateIndex = cursor.getColumnIndexOrThrow(Event.START_DATE)
            while (cursor.moveToNext()) {
                ContactBirthdayParser.parse(cursor.getString(dateIndex))?.let { return@use it }
            }
            null
        }
    }.getOrNull()
}
