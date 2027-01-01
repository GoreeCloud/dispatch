package com.goreecloud.dispatch

import android.content.Context

class MimePreferenceStore(context: Context, profile: DispatchProfile) {
    private val prefs = context.getSharedPreferences(profile.mimePreferenceFile, Context.MODE_PRIVATE)

    fun read(mime: String, now: Long): MimePreference? =
        (prefs.all[mime] as? String)?.let { MimePreferences.decode(mime, it) }?.takeIf { it.active(now) }

    fun all(now: Long): List<MimePreference> = FileRoute.supportedTypes.mapNotNull { read(it, now) }

    fun save(value: MimePreference, now: Long): Boolean {
        val valid = MimePreferences.create(value.mime, value.targetId, value.expiresAt) ?: return false
        if (!valid.active(now)) return false
        val editor = prefs.edit()
        for ((key, raw) in prefs.all) {
            if ((raw as? String)?.let { MimePreferences.decode(key, it) }?.active(now) != true) editor.remove(key)
        }
        return editor.putString(valid.mime, MimePreferences.encode(valid)).commit()
    }

    fun forget(mime: String): Boolean =
        mime in FileRoute.supportedTypes && prefs.edit().remove(mime).commit()

    fun clear(): Boolean = prefs.edit().clear().commit()
}
