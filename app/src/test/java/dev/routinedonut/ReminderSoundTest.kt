package dev.routinedonut

import dev.routinedonut.data.ReminderSound
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderSoundTest {
    @Test
    fun newInstallUsesMongle() {
        assertEquals(ReminderSound.Mongle, ReminderSound.resolve(null, false))
    }

    @Test
    fun existingInstallRetainsItsOriginalChannel() {
        assertEquals("starts", ReminderSound.resolve(null, true).channelId)
    }

    @Test
    fun selectionPersistsEvenWhenTheOriginalChannelExists() {
        ReminderSound.entries.forEach { sound ->
            assertEquals(sound, ReminderSound.resolve(sound.channelId, true))
        }
    }
}
