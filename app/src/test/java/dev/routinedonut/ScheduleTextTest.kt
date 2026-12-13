package dev.routinedonut

import dev.routinedonut.presentation.ScheduleText
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

internal val testText by lazy { textFor("values-ko", Locale.KOREAN, false) }

private fun textFor(folder: String, locale: Locale, twelve: Boolean): ScheduleText {
    val file = File("src/main/res/$folder/strings.xml")
    val strings =
        DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(file)
            .getElementsByTagName("string")
    val templates =
        (0 until strings.length).associate { index ->
            val element = strings.item(index) as Element
            val id = R.string::class.java.getField(element.getAttribute("name")).getInt(null)
            id to element.textContent
        }
    return ScheduleText(twelve, locale) { templates.getValue(it) }
}

class ScheduleTextTest {
    @Test
    fun localizedMidnightAndNoon() {
        val ko = textFor("values-ko", Locale.KOREAN, true)
        val en = textFor("values", Locale.ENGLISH, true)
        val ja = textFor("values-ja", Locale.JAPANESE, true)
        assertEquals("오전 12:00", ko.time(0))
        assertEquals("오후 12:00", ko.time(720))
        assertEquals("12:00 AM", en.time(1440))
        assertEquals("12:00 PM", en.time(720))
        assertEquals("午前12:00", ja.time(0))
        assertEquals("午後12:00", ja.time(720))
        assertEquals("24:00", testText.time(1440))
    }

    @Test
    fun formatCountsAndPercentages() {
        assertEquals("일정 12개 중 3개 완료", testText(R.string.history_progress, 12, 3))
        assertEquals("25%", testText(R.string.completion_percent, 25))
    }

    @Test
    fun userTextDoesNotBecomeAFormatPattern() {
        assertEquals("100% 집중 완료, 시작 전", testText(R.string.early_description, "100% 집중"))
    }
}
