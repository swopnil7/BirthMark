package io.github.swopnil.birthmark.core.reminder

import android.content.Context

internal class ReminderDeliveryStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun isSent(key: String): Boolean =
        preferences.getStringSet(KEY_SENT, emptySet()).orEmpty().contains(key)

    fun markSent(keys: Iterable<String>) {
        val updated = (preferences.getStringSet(KEY_SENT, emptySet()).orEmpty() + keys)
            .toList()
            .takeLast(MAX_DELIVERED_KEYS)
            .toSet()
        preferences.edit().putStringSet(KEY_SENT, updated).apply()
    }

    fun clearSent(keys: Iterable<String>) {
        val updated = preferences.getStringSet(KEY_SENT, emptySet()).orEmpty() - keys.toSet()
        preferences.edit().putStringSet(KEY_SENT, updated).apply()
    }

    fun isCelebrated(occurrenceKey: String): Boolean =
        preferences.getStringSet(KEY_CELEBRATED, emptySet()).orEmpty().contains(occurrenceKey)

    fun markCelebrated(occurrenceKeys: Iterable<String>) {
        val updated = (preferences.getStringSet(KEY_CELEBRATED, emptySet()).orEmpty() + occurrenceKeys)
            .toList()
            .takeLast(MAX_CELEBRATED_KEYS)
            .toSet()
        preferences.edit().putStringSet(KEY_CELEBRATED, updated).apply()
    }

    fun isSnoozed(deliveryKey: String, nowMillis: Long = System.currentTimeMillis()): Boolean =
        preferences.getLong(SNOOZE_KEY_PREFIX + deliveryKey, 0L) > nowMillis

    fun snooze(deliveryKeys: Iterable<String>, untilMillis: Long) {
        clearSent(deliveryKeys)
        preferences.edit().apply {
            deliveryKeys.forEach { key ->
                putLong(SNOOZE_KEY_PREFIX + key, untilMillis)
            }
        }.apply()
    }

    fun markIgnoreDismiss(notificationId: Int) {
        if (notificationId < 0) return
        preferences.edit().putBoolean(ignoreKey(notificationId), true).apply()
    }

    fun consumeIgnoreDismiss(notificationId: Int): Boolean {
        if (notificationId < 0) return false
        val key = ignoreKey(notificationId)
        val ignored = preferences.getBoolean(key, false)
        if (ignored) preferences.edit().remove(key).apply()
        return ignored
    }

    fun clearIgnoreDismiss(notificationId: Int) {
        if (notificationId < 0) return
        preferences.edit().remove(ignoreKey(notificationId)).apply()
    }

    private fun ignoreKey(notificationId: Int): String =
        IGNORE_DISMISS_PREFIX + notificationId

    fun clearExpiredSnoozes(nowMillis: Long = System.currentTimeMillis()) {
        val expired = preferences.all
            .filter { (key, value) ->
                key.startsWith(SNOOZE_KEY_PREFIX) &&
                    value is Long &&
                    value <= nowMillis
            }
            .keys
        if (expired.isEmpty()) return
        preferences.edit().apply {
            expired.forEach { key -> remove(key) }
        }.apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "birthmark_reminders"
        const val KEY_SENT = "sent_reminder_keys"
        const val KEY_CELEBRATED = "celebrated_occurrence_keys"
        const val SNOOZE_KEY_PREFIX = "snooze_until_"
        const val IGNORE_DISMISS_PREFIX = "ignore_dismiss_"
        const val MAX_DELIVERED_KEYS = 2000
        const val MAX_CELEBRATED_KEYS = 2000
    }
}
