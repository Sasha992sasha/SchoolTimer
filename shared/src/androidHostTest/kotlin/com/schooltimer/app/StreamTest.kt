package com.schooltimer.app

import kotlin.test.*

class StreamTest {
    @Test
    fun boundedFileRead() {
        assertEquals("Мова", readSchedule("Мова".byteInputStream()))
        assertFailsWith<ScheduleError> { readSchedule("x".repeat(1048577).byteInputStream()) }
    }

    @Test
    fun invalidUtf8DoesNotSilentlyChangeSubjectNames() {
        assertFailsWith<java.nio.charset.MalformedInputException> {
            readSchedule(byteArrayOf(0xC3.toByte(), 0x28).inputStream())
        }
    }
}
