package dev.routinedonut.presentation

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun LocalDate.label() = format(DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN))
