package com.umaimafawad711.fitnessposecoach.data.repository

import com.umaimafawad711.fitnessposecoach.data.SessionResult
import com.umaimafawad711.fitnessposecoach.data.local.DailyStat
import com.umaimafawad711.fitnessposecoach.data.local.WorkoutDao
import com.umaimafawad711.fitnessposecoach.data.local.WorkoutEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import java.util.Calendar

class WorkoutRepository(private val dao: WorkoutDao) {

    val workouts: Flow<List<WorkoutEntity>> = dao.observeAll()

    /** Last [days] calendar days including today. Days without a workout are simply absent. */
    fun observeDailyStats(days: Int): Flow<List<DailyStat>> {
        val since = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -(days - 1))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return dao.observeDailyStats(since)
    }

    /** Reps done today (device time zone) in every exercise except the plank. */
    fun observeTodayReps(): Flow<Int> = flow { emitAll(dao.observeRepsSince(startOfToday())) }

    suspend fun todayReps(): Int = observeTodayReps().first()

    /** Seconds of plank held today (device time zone). */
    fun observeTodayPlankSeconds(): Flow<Int> = flow { emitAll(dao.observeHoldSecondsSince(startOfToday())) }

    suspend fun todayPlankSeconds(): Int = observeTodayPlankSeconds().first()

    suspend fun save(result: SessionResult): Long = dao.insert(
        WorkoutEntity(
            exercise = result.exercise.name,
            timestamp = result.startedAtMs,
            durationSec = result.durationSec,
            reps = result.reps,
            formScore = result.formScore
        )
    )

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun clear() = dao.deleteAll()

    // Evaluated on every call, so a screen that stays open past midnight picks up the new day
    // as soon as it re-subscribes.
    private fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}