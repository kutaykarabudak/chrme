package com.example.chromeredirect.data

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import com.example.chromeredirect.RedirectService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

class RedirectRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _rules = MutableStateFlow(loadRulesList())
    val rules: StateFlow<List<RedirectRule>> = _rules.asStateFlow()

    private val _isEnabled = MutableStateFlow(isRedirectEnabled())
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            KEY_DATA -> _rules.value = loadRulesList()
            KEY_ENABLED -> _isEnabled.value = isRedirectEnabled()
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun isRedirectEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, true)

    fun setRedirectEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        _isEnabled.value = enabled
    }

    fun loadRulesMap(): Map<String, String> {
        val rawJson = prefs.getString(KEY_DATA, "{}") ?: "{}"
        return try {
            val json = JSONObject(rawJson)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, json.optString(key))
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun loadRulesList(): List<RedirectRule> {
        return loadRulesMap().map { (source, destination) ->
            RedirectRule(sourceHost = source, destinationUrl = destination)
        }
    }

    fun addOrUpdateRule(rule: RedirectRule) {
        val json = try {
            JSONObject(prefs.getString(KEY_DATA, "{}") ?: "{}")
        } catch (_: Exception) {
            JSONObject()
        }
        json.put(rule.sourceHost, rule.destinationUrl)
        prefs.edit().putString(KEY_DATA, json.toString()).apply()
        _rules.value = loadRulesList()
    }

    fun deleteRule(sourceHost: String) {
        val json = try {
            JSONObject(prefs.getString(KEY_DATA, "{}") ?: "{}")
        } catch (_: Exception) {
            JSONObject()
        }
        json.remove(sourceHost)
        prefs.edit().putString(KEY_DATA, json.toString()).apply()
        _rules.value = loadRulesList()
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        val accessibilityEnabled = try {
            Settings.Secure.getInt(
                appContext.contentResolver,
                Settings.Secure.ACCESSIBILITY_ENABLED
            ) == 1
        } catch (_: Settings.SettingNotFoundException) {
            false
        }
        if (!accessibilityEnabled) return false

        val enabledServices = Settings.Secure.getString(
            appContext.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val expectedComponent = ComponentName(appContext, RedirectService::class.java)
        val fullName = expectedComponent.flattenToString()
        val shortName = expectedComponent.flattenToShortString()

        return enabledServices.split(':').any { entry ->
            entry.equals(fullName, ignoreCase = true) ||
                entry.equals(shortName, ignoreCase = true)
        }
    }

    companion object {
        private const val PREFS_NAME = "rules"
        private const val KEY_DATA = "data"
        private const val KEY_ENABLED = "enabled"
    }
}
