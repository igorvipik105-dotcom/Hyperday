package com.hyperos.daywidget.domain

import com.hyperos.daywidget.data.ScheduleRepository
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

data class DayWidgetState(
    val badge: String,
    val title: String,
    val subtitle: String,
    val nextLine: String,
    val progress: Float
)

object DayStateCalculator {

    fun calculate(
        now: LocalDateTime,
        engGroup1: Boolean,
        techGroup1: Boolean,
        infoGroup: Boolean,
        nextPlanTask: String?
    ): DayWidgetState {
        val day = now.dayOfWeek
        val time = now.toLocalTime()
        val bells = ScheduleRepository.getBellsFor(day)
        val lessons = ScheduleRepository.getLessonsFor(day, engGroup1, techGroup1, infoGroup)
            .associateBy { it.slotNumber }

        val activeSlots = bells.mapNotNull { bell ->
            lessons[bell.number]?.let { bell to it }
        }

        if (activeSlots.isEmpty()) {
            return DayWidgetState(
                badge = "ВЫХОДНОЙ",
                title = "Уроков нет",
                subtitle = nextPlanTask ?: "Свободный день",
                nextLine = "Завтра первый урок в 08:00",
                progress = 0f
            )
        }

        val firstBell = activeSlots.first().first
        val firstLesson = activeSlots.first().second

        if (time.isBefore(firstBell.start)) {
            val mins = Duration.between(time, firstBell.start).toMinutes()
            return DayWidgetState(
                badge = "ДО ШКОЛЫ",
                title = "Через ${formatMins(mins)} начало",
                subtitle = "${firstLesson.subject} · ${firstLesson.room}",
                nextLine = "Звонок в ${firstBell.start}",
                progress = 0f
            )
        }

        for (i in activeSlots.indices) {
            val (bell, lesson) = activeSlots[i]
            if (!time.isBefore(bell.start) && time.isBefore(bell.end)) {
                val total = Duration.between(bell.start, bell.end).toMinutes().coerceAtLeast(1)
                val passed = Duration.between(bell.start, time).toMinutes()
                val left = Duration.between(time, bell.end).toMinutes()
                val next = activeSlots.getOrNull(i + 1)
                val nextText = if (next != null) {
                    "Далее (${next.first.start}): ${next.second.subject} · ${next.second.room}"
                } else {
                    "Это последний урок сегодня"
                }
                return DayWidgetState(
                    badge = "ИДЁТ УРОК",
                    title = "${lesson.subject} · ${lesson.room}",
                    subtitle = "До звонка: $left мин (${bell.end})",
                    nextLine = nextText,
                    progress = (passed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                )
            }

            val nextPair = activeSlots.getOrNull(i + 1)
            if (nextPair != null && !time.isBefore(bell.end) && time.isBefore(nextPair.first.start)) {
                val totalBreak = Duration.between(bell.end, nextPair.first.start).toMinutes().coerceAtLeast(1)
                val passedBreak = Duration.between(bell.end, time).toMinutes()
                val leftBreak = Duration.between(time, nextPair.first.start).toMinutes()
                return DayWidgetState(
                    badge = "ПЕРЕМЕНА",
                    title = "Осталось $leftBreak мин",
                    subtitle = "Иди в ${nextPair.second.room} → ${nextPair.second.subject}",
                    nextLine = "Звонок на урок в ${nextPair.first.start}",
                    progress = (passedBreak.toFloat() / totalBreak.toFloat()).coerceIn(0f, 1f)
                )
            }
        }

        if (!time.isBefore(LocalTime.of(21, 30))) {
            val tomorrow = now.plusDays(1).dayOfWeek
            val tomorrowLessons = ScheduleRepository.getLessonsFor(tomorrow, engGroup1, techGroup1, infoGroup)
            val tomorrowHint = if (tomorrowLessons.isNotEmpty()) {
                "Завтра к 08:00 (${tomorrowLessons.first().subject})"
            } else {
                "Завтра выходной"
            }
            return DayWidgetState(
                badge = "ОТБОЙ",
                title = "Пора готовиться ко сну",
                subtitle = tomorrowHint,
                nextLine = nextPlanTask ?: "Нажми «Лёг спать» перед сном",
                progress = 1f
            )
        }

        return DayWidgetState(
            badge = "ПОСЛЕ УРОКОВ",
            title = "Уроки закончились",
            subtitle = nextPlanTask ?: "План дня пуст",
            nextLine = "Всего уроков сегодня: ${activeSlots.size}",
            progress = 1f
        )
    }

    private fun formatMins(mins: Long): String {
        val h = mins / 60
        val m = mins % 60
        return if (h > 0) "${h}ч ${m}м" else "$m мин"
    }
}
