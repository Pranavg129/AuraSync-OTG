package com.pranavgoyal.aurasyncotg.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pranavgoyal.aurasyncotg.data.model.BackupSettings
import com.pranavgoyal.aurasyncotg.data.model.CustomFolderRule
import com.pranavgoyal.aurasyncotg.data.model.DefaultMediaFolder
import com.pranavgoyal.aurasyncotg.data.model.DuplicatePolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aurasync_prefs")

class AppPreferences(private val context: Context) {

    private object Keys {
        val AUTO_BACKUP_ON_CONNECT = booleanPreferencesKey("auto_backup_on_connect")
        val AUTO_DELETE_AFTER_VERIFY = booleanPreferencesKey("auto_delete_after_verify")
        val ENABLED_DEFAULT_FOLDERS = stringSetPreferencesKey("enabled_default_folders")
        val CUSTOM_FOLDERS_JSON = stringPreferencesKey("custom_folders_json")
        val DESTINATION_TREE_URI = stringPreferencesKey("destination_tree_uri")
        val DESTINATION_DISPLAY_NAME = stringPreferencesKey("destination_display_name")
        val DUPLICATE_POLICY = stringPreferencesKey("duplicate_policy")
        val WARN_LOW_BATTERY = booleanPreferencesKey("warn_low_battery")
    }

    val settingsFlow: Flow<BackupSettings> = context.dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            val defaultFolders = prefs[Keys.ENABLED_DEFAULT_FOLDERS] ?: setOf(
                DefaultMediaFolder.CAMERA.id,
                DefaultMediaFolder.PICTURES.id,
                DefaultMediaFolder.MOVIES.id
            )
            val customJson = prefs[Keys.CUSTOM_FOLDERS_JSON].orEmpty()
            val policyName = prefs[Keys.DUPLICATE_POLICY] ?: DuplicatePolicy.RENAME.name
            val policy = runCatching { DuplicatePolicy.valueOf(policyName) }
                .getOrDefault(DuplicatePolicy.RENAME)

            BackupSettings(
                autoBackupOnConnect = prefs[Keys.AUTO_BACKUP_ON_CONNECT] ?: true,
                autoDeleteAfterVerify = prefs[Keys.AUTO_DELETE_AFTER_VERIFY] ?: false,
                enabledDefaultFolders = defaultFolders,
                customFolders = decodeCustomFolders(customJson),
                destinationTreeUri = prefs[Keys.DESTINATION_TREE_URI],
                destinationDisplayName = prefs[Keys.DESTINATION_DISPLAY_NAME] ?: "AuraSync_Backup",
                duplicatePolicy = policy,
                warnOnLowBattery = prefs[Keys.WARN_LOW_BATTERY] ?: true
            )
        }

    suspend fun setAutoBackupOnConnect(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_ON_CONNECT] = enabled }
    }

    suspend fun setAutoDeleteAfterVerify(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DELETE_AFTER_VERIFY] = enabled }
    }

    suspend fun toggleDefaultFolder(folderId: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.ENABLED_DEFAULT_FOLDERS] ?: setOf(
                DefaultMediaFolder.CAMERA.id,
                DefaultMediaFolder.PICTURES.id,
                DefaultMediaFolder.MOVIES.id
            )).toMutableSet()
            if (enabled) current.add(folderId) else current.remove(folderId)
            prefs[Keys.ENABLED_DEFAULT_FOLDERS] = current
        }
    }

    suspend fun addCustomFolder(rule: CustomFolderRule) {
        context.dataStore.edit { prefs ->
            val current = decodeCustomFolders(prefs[Keys.CUSTOM_FOLDERS_JSON].orEmpty()).toMutableList()
            if (current.none { it.uriString == rule.uriString }) {
                current.add(rule)
                prefs[Keys.CUSTOM_FOLDERS_JSON] = encodeCustomFolders(current)
            }
        }
    }

    suspend fun removeCustomFolder(uriString: String) {
        context.dataStore.edit { prefs ->
            val current = decodeCustomFolders(prefs[Keys.CUSTOM_FOLDERS_JSON].orEmpty())
                .filterNot { it.uriString == uriString }
            prefs[Keys.CUSTOM_FOLDERS_JSON] = encodeCustomFolders(current)
        }
    }

    suspend fun setDestinationFolder(uriString: String?, displayName: String) {
        context.dataStore.edit { prefs ->
            if (uriString != null) {
                prefs[Keys.DESTINATION_TREE_URI] = uriString
            } else {
                prefs.remove(Keys.DESTINATION_TREE_URI)
            }
            prefs[Keys.DESTINATION_DISPLAY_NAME] = displayName
        }
    }

    suspend fun setDuplicatePolicy(policy: DuplicatePolicy) {
        context.dataStore.edit { it[Keys.DUPLICATE_POLICY] = policy.name }
    }

    suspend fun setWarnOnLowBattery(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WARN_LOW_BATTERY] = enabled }
    }

    private fun encodeCustomFolders(list: List<CustomFolderRule>): String {
        val arr = JSONArray()
        list.forEach { rule ->
            arr.put(
                JSONObject().apply {
                    put("uri", rule.uriString)
                    put("name", rule.displayName)
                    put("hint", rule.pathHint)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeCustomFolders(json: String): List<CustomFolderRule> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        CustomFolderRule(
                            uriString = obj.optString("uri"),
                            displayName = obj.optString("name", "Custom Folder"),
                            pathHint = obj.optString("hint", "SAF Folder")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
