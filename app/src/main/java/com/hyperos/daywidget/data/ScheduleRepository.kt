package com.hyperos.daywidget.data

import java.time.DayOfWeek
import java.time.LocalTime

data class BellSlot(
    val number: Int,
    val label: String,
    val start: LocalTime,
    val end: LocalTime
)

data class LessonItem(
    val slotNumber: Int,
    val subject: String,
    val room: String
)

object ScheduleRepository {

    val bellsMonThu = listOf(
        BellSlot(0, "Классный час", LocalTime.of(8, 0), LocalTime.of(8, 30)),
        BellSlot(1, "1 урок", LocalTime.of(8, 45), LocalTime.of(9, 25)),
        BellSlot(2, "2 урок", LocalTime.of(9, 40), LocalTime.of(10, 20)),
        BellSlot(3, "3 урок", LocalTime.of(10, 35), LocalTime.of(11, 15)),
        BellSlot(4, "4 урок", LocalTime.of(11, 35), LocalTime.of(12, 15)),
        BellSlot(5, "5 урок", LocalTime.of(12, 25), LocalTime.of(13, 5)),
        BellSlot(6, "6 урок", LocalTime.of(13, 20), LocalTime.of(14, 0)),
        BellSlot(7, "7 урок", LocalTime.of(14, 10), LocalTime.of(14, 50)),
        BellSlot(8, "8 урок", LocalTime.of(14, 55), LocalTime.of(15, 35)),
        BellSlot(9, "9 урок", LocalTime.of(15, 40), LocalTime.of(16, 20)),
        BellSlot(10, "10 урок", LocalTime.of(16, 25), LocalTime.of(17, 5))
    )

    val bellsOtherDays = listOf(
        BellSlot(1, "1 урок", LocalTime.of(8, 0), LocalTime.of(8, 40)),
        BellSlot(2, "2 урок", LocalTime.of(8, 55), LocalTime.of(9, 35)),
        BellSlot(3, "3 урок", LocalTime.of(9, 50), LocalTime.of(10, 30)),
        BellSlot(4, "4 урок", LocalTime.of(10, 50), LocalTime.of(11, 30)),
        BellSlot(5, "5 урок", LocalTime.of(11, 45), LocalTime.of(12, 25)),
        BellSlot(6, "6 урок", LocalTime.of(12, 40), LocalTime.of(13, 20)),
        BellSlot(7, "7 урок", LocalTime.of(13, 35), LocalTime.of(14, 15)),
        BellSlot(8, "8 урок", LocalTime.of(14, 25), LocalTime.of(15, 5)),
        BellSlot(9, "9 урок", LocalTime.of(15, 15), LocalTime.of(15, 55)),
        BellSlot(10, "10 урок", LocalTime.of(16, 0), LocalTime.of(16, 40))
    )

    fun getBellsFor(day: DayOfWeek): List<BellSlot> = when (day) {
        DayOfWeek.MONDAY, DayOfWeek.THURSDAY -> bellsMonThu
        DayOfWeek.SUNDAY -> emptyList()
        else -> bellsOtherDays
    }

    fun getLessonsFor(
        day: DayOfWeek,
        engGroup1: Boolean = true,
        techGroup1: Boolean = true,
        infoGroup: Boolean = true
    ): List<LessonItem> {
        val engRoom = if (engGroup1) "каб. 110" else "каб. 309"
        val techRoom = if (techGroup1) "каб. 103" else "каб. 101"

        return when (day) {
            DayOfWeek.MONDAY -> listOf(
                LessonItem(0, "Разговоры о важном", "каб. 208"),
                LessonItem(1, "Физика", "каб. 205"),
                LessonItem(2, "Англ. язык", engRoom),
                LessonItem(3, "История", "каб. 312"),
                LessonItem(4, "ОБиЗР", "каб. 102"),
                LessonItem(5, "Музыка", "каб. 217"),
                LessonItem(6, "Химия", "каб. 305")
            )
            DayOfWeek.TUESDAY -> listOf(
                LessonItem(1, "Труд (технология)", techRoom),
                LessonItem(2, "География", "каб. 307"),
                LessonItem(3, "Англ. язык", engRoom),
                LessonItem(4, "Рус. язык", "каб. 216"),
                LessonItem(5, "Литература", "каб. 216"),
                LessonItem(6, "Геометрия", "каб. 303"),
                LessonItem(7, "Читательская гр.", "каб. 216")
            )
            DayOfWeek.WEDNESDAY -> listOf(
                LessonItem(1, "Биология", "каб. 306"),
                LessonItem(2, "Физкультура", "Бол. спортзал"),
                LessonItem(3, "Алгебра", "каб. 303"),
                LessonItem(4, "Химия", "каб. 305"),
                if (infoGroup) LessonItem(5, "Информатика", "каб. 112")
                else LessonItem(5, "Англ. язык", "каб. 110"),
                LessonItem(6, "История", "каб. 312"),
                LessonItem(7, "Секция «Фин...»", "каб. 312")
            )
            DayOfWeek.THURSDAY -> listOf(
                LessonItem(0, "Россия — мои горизонты", "каб. 208"),
                LessonItem(1, "Геометрия", "каб. 303"),
                LessonItem(2, "История", "каб. 312"),
                LessonItem(3, "Физика", "каб. 205"),
                LessonItem(4, "Вероятность и стат.", "каб. 303"),
                LessonItem(5, "Рус. язык", "каб. 216"),
                LessonItem(6, "Литература", "каб. 216"),
                LessonItem(7, "Физкультура", "Бол. спортзал")
            )
            DayOfWeek.FRIDAY -> listOf(
                LessonItem(1, "Алгебра", "каб. 303"),
                if (infoGroup) LessonItem(2, "Информатика", "каб. 112")
                else LessonItem(2, "Англ. язык", "каб. 309"),
                LessonItem(3, "Биология", "каб. 306"),
                LessonItem(4, "Рус. язык", "каб. 216"),
                LessonItem(5, "Алгебра", "каб. 303"),
                LessonItem(6, "География", "каб. 307"),
                LessonItem(7, "Модуль «Плав...»", "без каб.")
            )
            DayOfWeek.SATURDAY -> listOf(
                LessonItem(1, "Семьеведение", "каб. 208"),
                LessonItem(2, "Проектно-иссл.", "каб. 205"),
                LessonItem(3, "Кр. «Умелые руки»", "каб. 101"),
                LessonItem(4, "Кружок «Мат...»", "каб. 303"),
                LessonItem(5, "РДДМ", "без каб.")
            )
            DayOfWeek.SUNDAY -> emptyList()
        }
    }
}
