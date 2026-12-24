package com.hyouka56.contacts_flutter

import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName

data class Contact(val id: Long, val name: String, val phones: List<String>) {
    val initials: String
        get() {
            val words = name.split(Regex("\\s+")).filter { it.isNotEmpty() }
            fun first(word: String) = word.substring(0, word.offsetByCodePoints(0, 1)).uppercase()
            return when (words.size) {
                0 -> "?"
                1 -> first(words[0])
                else -> first(words.first()) + first(words.last())
            }
        }
}

fun ContentResolver.loadContacts(): List<Contact> {
    val phones = HashMap<Long, MutableList<String>>()
    query(Phone.CONTENT_URI, arrayOf(Phone.CONTACT_ID, Phone.NUMBER), null, null, null)?.use {
        while (it.moveToNext()) {
            val number = it.getString(1) ?: continue
            if (number.isNotEmpty()) phones.getOrPut(it.getLong(0)) { mutableListOf() }.add(number)
        }
    }
    val result = mutableListOf<Contact>()
    val columns = arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
    query(ContactsContract.Contacts.CONTENT_URI, columns, null, null, null)?.use {
        while (it.moveToNext()) {
            val id = it.getLong(0)
            val name = it.getString(1)?.trim().orEmpty().ifEmpty { "Unnamed contact" }
            result.add(Contact(id, name, phones[id]?.distinct().orEmpty()))
        }
    }
    return result.sortedBy { it.name.lowercase() }
}

fun ContentResolver.deleteContact(id: Long): Boolean = delete(
    ContactsContract.RawContacts.CONTENT_URI,
    "${ContactsContract.RawContacts.CONTACT_ID}=?",
    arrayOf(id.toString()),
) > 0

fun ContentResolver.addContact(fullName: String, number: String) {
    val parts = fullName.split(Regex("\\s+"), limit = 2)
    fun data(type: String) = ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
        .withValue(ContactsContract.Data.MIMETYPE, type)
    val operations = arrayListOf(
        ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
            .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
            .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
            .build(),
        data(StructuredName.CONTENT_ITEM_TYPE)
            .withValue(StructuredName.GIVEN_NAME, parts[0])
            .withValue(StructuredName.FAMILY_NAME, parts.getOrElse(1) { "" })
            .build(),
        data(Phone.CONTENT_ITEM_TYPE)
            .withValue(Phone.NUMBER, number)
            .withValue(Phone.TYPE, Phone.TYPE_MOBILE)
            .build(),
    )
    applyBatch(ContactsContract.AUTHORITY, operations)
}
