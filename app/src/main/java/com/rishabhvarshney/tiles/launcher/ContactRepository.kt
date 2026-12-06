package com.rishabhvarshney.tiles.launcher

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A contact the user picked for a People tile. The number is what the tile dials. */
data class PickedPerson(val name: String, val number: String)

/**
 * Reads the contact the user picked in the system contacts picker.
 *
 * The picker grants read access to just the picked row, so the launcher needs no
 * contacts permission. Only the name and number are kept.
 */
class ContactRepository(private val context: Context) {

    suspend fun readPicked(uri: Uri): PickedPerson? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.query(
                uri,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val number = cursor.getString(1)?.takeIf { it.isNotBlank() } ?: return@use null
                val name = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: number
                PickedPerson(name = name, number = number)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Picked contact is not readable", e)
            null
        }
    }

    private companion object {
        const val TAG = "ContactRepository"
    }
}
