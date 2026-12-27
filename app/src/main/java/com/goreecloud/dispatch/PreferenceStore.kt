package com.goreecloud.dispatch

import android.content.Context

/** Private platform preferences, no new dependency. This is not an Open Sync integration. */
class PreferenceStore(context: Context, profile: DispatchProfile = DispatchProfile.PERSONAL) {
    private val prefs = context.getSharedPreferences(profile.preferenceFile, Context.MODE_PRIVATE)
    fun read(host: String, now: Long): SavedPreference? {
        val raw = prefs.all[host] as? String ?: return null
        return PreferenceCodec.decode(host, raw)?.takeIf { it.active(now) }
    }
    fun all(now: Long): List<SavedPreference> = prefs.all.keys.mapNotNull { read(it, now) }
    fun save(value: SavedPreference, now: Long): Boolean {
        val valid = PreferenceCodec.create(value.host, value.targetId, value.expiresAt) ?: return false
        if (!valid.active(now)) return false
        val all = prefs.all
        val editor = prefs.edit()
        var activeCount = 0
        for ((host, raw) in all) {
            val record = (raw as? String)?.let { PreferenceCodec.decode(host, it) }
            if (record == null || !record.active(now)) editor.remove(host)
            else if (host != value.host) activeCount++
        }
        if (activeCount >= PreferenceCodec.MAX_RECORDS) return false
        return editor.putString(value.host, PreferenceCodec.encode(valid)).commit()
    }
    fun forget(host: String): Boolean = prefs.edit().remove(host).commit()
    fun clear(): Boolean = prefs.edit().clear().commit()
}
