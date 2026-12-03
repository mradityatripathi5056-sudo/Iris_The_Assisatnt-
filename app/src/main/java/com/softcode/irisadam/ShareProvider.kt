package com.softcode.irisadam

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException

/** Lets WhatsApp and other apps read one picture Iris prepared for sending (read-only, cache folder only). */
class ShareProvider : ContentProvider() {

    companion object {
        fun authority(ctx: Context) = ctx.packageName + ".share"

        fun dir(ctx: Context): File = File(ctx.cacheDir, "share").apply { mkdirs() }

        fun uri(ctx: Context, f: File): Uri = Uri.parse("content://" + authority(ctx) + "/" + Uri.encode(f.name))

        /** A new empty file to write a picture into; old ones are cleaned up. */
        fun newFile(ctx: Context, ext: String): File {
            val d = dir(ctx)
            val old = System.currentTimeMillis() - 3_600_000L
            d.listFiles()?.forEach { if (it.lastModified() < old) it.delete() }
            return File(d, "iris_" + System.currentTimeMillis() + "." + ext)
        }
    }

    override fun onCreate() = true

    private fun file(uri: Uri): File? {
        val ctx = context ?: return null
        val name = uri.lastPathSegment ?: return null
        if (name.contains('/') || name.contains("..")) return null
        val f = File(dir(ctx), name)
        return if (f.isFile) f else null
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw SecurityException("read only")
        val f = file(uri) ?: throw FileNotFoundException(uri.toString())
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String {
        val n = uri.lastPathSegment.orEmpty().lowercase()
        return when {
            n.endsWith(".png") -> "image/png"
            n.endsWith(".webp") -> "image/webp"
            else -> "image/jpeg"
        }
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val f = file(uri)
        val cols = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val c = MatrixCursor(cols)
        if (f != null) {
            c.addRow(cols.map {
                when (it) {
                    OpenableColumns.DISPLAY_NAME -> f.name
                    OpenableColumns.SIZE -> f.length()
                    else -> null
                }
            }.toTypedArray())
        }
        return c
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
}
