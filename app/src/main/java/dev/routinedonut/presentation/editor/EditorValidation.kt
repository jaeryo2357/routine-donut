package dev.routinedonut.presentation.editor

internal enum class EditorField { Name, Start, End, Days }

internal data class EditorErrors(
    val missingName: Boolean,
    val invalidStart: Boolean,
    val invalidEnd: Boolean,
    val equalTimes: Boolean,
    val missingDays: Boolean,
) {
    val first: EditorField?
        get() = when {
            missingName -> EditorField.Name
            invalidStart -> EditorField.Start
            invalidEnd || equalTimes -> EditorField.End
            missingDays -> EditorField.Days
            else -> null
        }
}

internal fun validateEditor(
    name: String,
    start: Int?,
    end: Int?,
    requiresDays: Boolean,
    days: Set<Int>,
) = EditorErrors(
    missingName = name.isBlank(),
    invalidStart = start == null,
    invalidEnd = end == null,
    equalTimes = start != null && start == end,
    missingDays = requiresDays && days.isEmpty(),
)
