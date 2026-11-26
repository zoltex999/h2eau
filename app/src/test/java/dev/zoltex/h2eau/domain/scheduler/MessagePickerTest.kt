package dev.zoltex.h2eau.domain.scheduler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.random.Random

class MessagePickerTest {

    @Test
    fun neverPicksTheSameMessageTwiceInARow() {
        val random = Random(7)
        var last: String? = null
        repeat(200) {
            val key = MessagePicker.pick(MessageTone.ON_TRACK, count = 3, lastKey = last, random = random)
            assertNotEquals(last, key)
            last = key
        }
    }

    @Test
    fun singleMessageToneStillWorks() {
        assertEquals("IGNORED:0", MessagePicker.pick(MessageTone.IGNORED, 1, "IGNORED:0", Random(1)))
    }

    @Test
    fun fillsAllPlaceholders() {
        val text = MessagePicker.fill("{streak} jours. Pour {reste} ml, {suggere} ml", rest = 1450, streak = 12, suggested = 250)
        assertEquals("12 jours. Pour 1 450 ml, 250 ml", text)
    }

    @Test
    fun oneDayStreakIsSingular() {
        assertEquals("Ta streak de 1 jour", MessagePicker.fill("Ta streak de {streak} jours", 0, 1, 0))
    }

    @Test
    fun ignoredMessageIsShownOnlyOnceAtTheThirdIgnoredReminder() {
        assertEquals(MessageTone.IGNORED, MessageTones.forReminder(0, java.time.LocalTime.NOON, 0, 3))
        assertEquals(MessageTone.ON_TRACK, MessageTones.forReminder(0, java.time.LocalTime.NOON, 0, 4))
    }

    @Test
    fun indexOfKeyReadsTheMessageIndex() {
        assertEquals(2, MessagePicker.indexOf("FAR_BEHIND:2"))
    }
}
