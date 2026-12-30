package com.example.carrom

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.carromDataStore by preferencesDataStore(name = "carrom_aim_prefs")

data class StoredPreferences(
    val settings: CarromSettings,
    val clearedDrillIds: Set<String>,
    val bestShotByDrill: Map<String, Int>,
)

class CarromPreferencesRepository(private val context: Context) {

    private object Keys {
        val GUIDE_DEPTH = intPreferencesKey("guide_depth")
        val SHOW_DEFLECTION = booleanPreferencesKey("show_deflection")
        val SHOW_GHOST_BALL = booleanPreferencesKey("show_ghost_ball")
        val SHOW_POCKET_LOCK = booleanPreferencesKey("show_pocket_lock")
        val SURFACE_SPEED = stringPreferencesKey("surface_speed")
        val DRAG_STYLE = stringPreferencesKey("drag_style")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val CLEARED_DRILLS = stringSetPreferencesKey("cleared_drills")
        val BEST_SHOTS_RAW = stringPreferencesKey("best_shots_raw")
    }

    val storedFlow: Flow<StoredPreferences> = context.carromDataStore.data.map { prefs ->
        val speedName = prefs[Keys.SURFACE_SPEED] ?: SurfaceSpeed.CLUB.name
        val dragName = prefs[Keys.DRAG_STYLE] ?: DragStyle.PULL_BACK.name
        val settings = CarromSettings(
            guideDepth = (prefs[Keys.GUIDE_DEPTH] ?: 2).coerceIn(0, 3),
            showDeflection = prefs[Keys.SHOW_DEFLECTION] ?: true,
            showGhostBall = prefs[Keys.SHOW_GHOST_BALL] ?: true,
            showPocketLock = prefs[Keys.SHOW_POCKET_LOCK] ?: true,
            surfaceSpeed = SurfaceSpeed.entries.firstOrNull { it.name == speedName } ?: SurfaceSpeed.CLUB,
            dragStyle = DragStyle.entries.firstOrNull { it.name == dragName } ?: DragStyle.PULL_BACK,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
        )
        val cleared = prefs[Keys.CLEARED_DRILLS] ?: emptySet()
        val bestMap = decodeBestShots(prefs[Keys.BEST_SHOTS_RAW].orEmpty())
        StoredPreferences(settings, cleared, bestMap)
    }

    suspend fun saveSettings(settings: CarromSettings) {
        context.carromDataStore.edit { prefs ->
            prefs[Keys.GUIDE_DEPTH] = settings.guideDepth.coerceIn(0, 3)
            prefs[Keys.SHOW_DEFLECTION] = settings.showDeflection
            prefs[Keys.SHOW_GHOST_BALL] = settings.showGhostBall
            prefs[Keys.SHOW_POCKET_LOCK] = settings.showPocketLock
            prefs[Keys.SURFACE_SPEED] = settings.surfaceSpeed.name
            prefs[Keys.DRAG_STYLE] = settings.dragStyle.name
            prefs[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
        }
    }

    suspend fun markDrillCleared(drillId: String, shotsUsed: Int) {
        context.carromDataStore.edit { prefs ->
            val currentSet = prefs[Keys.CLEARED_DRILLS]?.toMutableSet() ?: mutableSetOf()
            currentSet.add(drillId)
            prefs[Keys.CLEARED_DRILLS] = currentSet

            val bestMap = decodeBestShots(prefs[Keys.BEST_SHOTS_RAW].orEmpty()).toMutableMap()
            val prev = bestMap[drillId]
            if (prev == null || shotsUsed < prev) {
                bestMap[drillId] = shotsUsed
            }
            prefs[Keys.BEST_SHOTS_RAW] = encodeBestShots(bestMap)
        }
    }

    private fun decodeBestShots(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(",")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val value = parts[1].toIntOrNull()
                    if (value != null) parts[0] to value else null
                } else {
                    null
                }
            }
            .toMap()
    }

    private fun encodeBestShots(map: Map<String, Int>): String {
        return map.entries.joinToString(",") { "${it.key}:${it.value}" }
    }
}
