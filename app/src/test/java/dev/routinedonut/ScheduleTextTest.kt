package dev.routinedonut

import dev.routinedonut.presentation.ScheduleText
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

// Read the same default templates as Android while keeping formatting tests on the JVM.
internal val testText by lazy {
    val file = File("src/main/res/values-ko/strings.xml")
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
    ScheduleText { templates.getValue(it) }
}

class ScheduleTextTest {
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
