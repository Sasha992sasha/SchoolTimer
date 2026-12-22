package com.schooltimer.app

import java.io.InputStream
import java.io.InputStreamReader
import com.schooltimer.app.resources.*

fun readSchedule(input: InputStream): String =
    InputStreamReader(input, Charsets.UTF_8.newDecoder()).buffered().use { reader ->
        val text = StringBuilder()
        val buffer = CharArray(8192)
        while (true) {
            val count = reader.read(buffer)
            if (count < 0) break
            if (text.length + count > MAX_CHARS) throw ScheduleError(Res.string.too_large)
            text.append(buffer, 0, count)
        }
        text.toString()
    }
