package com.yasli.arama

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.PhoneLookup

/** Numarayı rehberde arar; bulunamazsa (null, null). */
fun lookupContact(ctx: Context, number: String): Pair<String?, Bitmap?> {
    if (number.isBlank() ||
        ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED
    ) return null to null

    val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
    ctx.contentResolver.query(uri, arrayOf(PhoneLookup._ID, PhoneLookup.DISPLAY_NAME), null, null, null)
        ?.use { c ->
            if (!c.moveToFirst()) return null to null
            val contactUri = ContentUris.withAppendedId(Contacts.CONTENT_URI, c.getLong(0))
            val photo = Contacts.openContactPhotoInputStream(ctx.contentResolver, contactUri, true)
                ?.use { BitmapFactory.decodeStream(it) }
            return c.getString(1) to photo
        }
    return null to null
}
