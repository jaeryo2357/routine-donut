package dev.routinedonut.data

// Keep stable channel IDs so Android retains the user's system-level choices.
enum class ReminderSound(val channelId: String) {
    Mongle("starts_mongle"),
    System("starts"),
    Silent("starts_silent");

    companion object {
        fun resolve(saved: String?, hasLegacyChannel: Boolean): ReminderSound =
            entries.firstOrNull { it.channelId == saved }
                ?: if (hasLegacyChannel) System else Mongle
    }
}
