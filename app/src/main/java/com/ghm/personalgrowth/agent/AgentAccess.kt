package com.ghm.personalgrowth.agent

import android.content.Context

/**
 * Per-module AI access toggles. Separate from Android OS permissions.
 */
object AgentAccess {
    private const val PREFS = "ai_agent_access"

    enum class Module(val key: String) {
        PLAN("plan"),
        TASKS("tasks"),
        REMINDERS("reminders"),
        FITNESS("fitness"),
        STEPS("steps"),
        NUTRITION("nutrition"),
        SLEEP("sleep"),
        HABITS("habits"),
        CHALLENGES("challenges")
    }

    fun isEnabled(context: Context, module: Module): Boolean {
        return prefs(context).getBoolean(module.key, true)
    }

    fun setEnabled(context: Context, module: Module, enabled: Boolean) {
        prefs(context).edit().putBoolean(module.key, enabled).apply()
    }

    fun enabledModules(context: Context): List<String> {
        return Module.entries.filter { isEnabled(context, it) }.map { it.key }
    }

    fun speakReplies(context: Context): Boolean =
        prefs(context).getBoolean("speak_replies", true)

    fun setSpeakReplies(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean("speak_replies", enabled).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
