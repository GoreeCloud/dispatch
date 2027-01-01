package com.goreecloud.dispatch

import android.content.Context

class RuleStore(context: Context, profile: DispatchProfile = DispatchProfile.PERSONAL) {
    private val prefs = context.getSharedPreferences(profile.ruleFile, Context.MODE_PRIVATE)
    fun read(): List<Rule> = prefs.all.entries.mapNotNull { (id, raw) ->
        (raw as? String)?.let { Studio.decode(id, it) }
    }.sortedWith(compareByDescending<Rule> { it.priority }.thenByDescending { it.pathPrefix.length }.thenBy { it.id })
    fun save(rule: Rule): Boolean {
        val valid = Studio.create(rule.id, rule.host, rule.pathPrefix, rule.targetId, rule.priority, rule.enabled) ?: return false
        if (rule.expiresAt != null || (!prefs.contains(valid.id) && prefs.all.size >= Studio.LIMIT)) return false
        return prefs.edit().putString(valid.id, Studio.encode(valid)).commit()
    }
    fun clear(): Boolean = prefs.edit().clear().commit()
    fun delete(id: String): Boolean = prefs.edit().remove(id).commit()
}
