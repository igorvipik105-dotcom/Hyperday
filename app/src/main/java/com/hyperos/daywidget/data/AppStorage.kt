package com.hyperos.daywidget.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

val Context.dataStore by preferencesDataStore(name = "hyper_day_prefs")

data class UserPrefs(
    val apiKey: String = "",
    val modelName: String = "gemini-2.5-flash",
    val engGroup1: Boolean = true,
    val techGroup1: Boolean = true,
    val infoGroup: Boolean = true,
    val isSleeping: Boolean = false,
    val sleepStartEpochMs: Long = 0L,
    val lastSleepSummary: String = "Нет записей сна",
    val planTasks: List<String> = emptyList()
)

object AppStorage {
    private val API_KEY = stringPreferencesKey("api_key")
    private val MODEL_NAME = stringPreferencesKey("model_name")
    private val ENG_G1 = booleanPreferencesKey("eng_g1")
    private val TECH_G1 = booleanPreferencesKey("tech_g1")
    private val INFO_G = booleanPreferencesKey("info_g")
    private val IS_SLEEPING = booleanPreferencesKey("is_sleeping")
    private val SLEEP_START = longPreferencesKey("sleep_start")
    private val LAST_SLEEP = stringPreferencesKey("last_sleep")
    private val PLAN_TASKS = stringSetPreferencesKey("plan_tasks")

    suspend fun load(context: Context): UserPrefs = context.dataStore.data.map { p ->
        UserPrefs(
            apiKey = p[API_KEY] ?: "",
            modelName = p[MODEL_NAME] ?: "gemini-2.5-flash",
            engGroup1 = p[ENG_G1] ?: true,
            techGroup1 = p[TECH_G1] ?: true,
            infoGroup = p[INFO_G] ?: true,
            isSleeping = p[IS_SLEEPING] ?: false,
            sleepStartEpochMs = p[SLEEP_START] ?: 0L,
            lastSleepSummary = p[LAST_SLEEP] ?: "Нет записей сна",
            planTasks = p[PLAN_TASKS]?.toList()?.sorted() ?: emptyList()
        )
    }.first()

    suspend fun toggleSleep(context: Context, rating: Int = 4) {
        val nowMs = System.currentTimeMillis()
        val fmt = DateTimeFormatter.ofPattern("HH:mm")
        context.dataStore.edit { p ->
            val sleeping = p[IS_SLEEPING] ?: false
            if (!sleeping) {
                p[IS_SLEEPING] = true
                p[SLEEP_START] = nowMs
                val startTime = Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault()).toLocalTime()
                p[LAST_SLEEP] = "Спит с ${startTime.format(fmt)}..."
            } else {
                val startMs = p[SLEEP_START] ?: nowMs
                val mins = Duration.ofMillis((nowMs - startMs).coerceAtLeast(0)).toMinutes()
                val startT = Instant.ofEpochMilli(startMs).atZone(ZoneId.systemDefault()).toLocalTime().format(fmt)
                val endT = Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault()).toLocalTime().format(fmt)
                p[IS_SLEEPING] = false
                p[LAST_SLEEP] = "${mins / 60}ч ${mins % 60}м · $rating/5 ($startT–$endT)"
            }
        }
    }

    suspend fun addTask(context: Context, task: String) {
        if (task.isBlank()) return
        context.dataStore.edit { p ->
            val set = (p[PLAN_TASKS] ?: emptySet()).toMutableSet()
            set.add(task.trim())
            p[PLAN_TASKS] = set
        }
    }

    suspend fun removeTask(context: Context, task: String) {
        context.dataStore.edit { p ->
            val set = (p[PLAN_TASKS] ?: emptySet()).toMutableSet()
            set.remove(task)
            p[PLAN_TASKS] = set
        }
    }

    suspend fun saveSettings(
        context: Context,
        apiKey: String,
        model: String,
        engG1: Boolean,
        techG1: Boolean,
        infoG: Boolean
    ) {
        context.dataStore.edit { p ->
            p[API_KEY] = apiKey.trim()
            p[MODEL_NAME] = model
            p[ENG_G1] = engG1
            p[TECH_G1] = techG1
            p[INFO_G] = infoG
        }
    }
}
