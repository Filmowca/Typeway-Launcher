package com.typeway.launcher.data

/** Parsed component identity: base `pkg/cls` key plus optional secondary-profile serial. */
data class ParsedComponentKey(
    val componentKey: String,
    val userSerialNumber: Long,
)

/**
 * Stable app identity keys with multi-profile support.
 *
 * The primary user profile keeps the legacy component key (`pkg/cls`) so existing favorites,
 * folders, aliases, hidden-app keys and backups keep working without migration. Secondary user
 * profiles (work profile, Samsung Dual Messenger / cloned apps) append `#user:<serial>`.
 */
object ComponentKeys {
    const val PRIMARY_USER_SERIAL_NUMBER = 0L
    private const val PROFILE_SUFFIX = "#user:"

    fun forComponent(
        baseComponentKey: String,
        userSerialNumber: Long = PRIMARY_USER_SERIAL_NUMBER,
    ): String {
        val base = baseComponentKey.trim()
        if (base.isEmpty()) return ""
        return if (userSerialNumber == PRIMARY_USER_SERIAL_NUMBER) {
            base
        } else {
            "$base$PROFILE_SUFFIX$userSerialNumber"
        }
    }

    fun parse(key: String): ParsedComponentKey {
        val trimmed = key.trim()
        val index = trimmed.lastIndexOf(PROFILE_SUFFIX)
        if (index > 0 && index + PROFILE_SUFFIX.length < trimmed.length) {
            val serial = trimmed.substring(index + PROFILE_SUFFIX.length).toLongOrNull()
            if (serial != null && serial >= PRIMARY_USER_SERIAL_NUMBER) {
                return ParsedComponentKey(
                    componentKey = trimmed.substring(0, index),
                    userSerialNumber = serial,
                )
            }
        }
        // Legacy / malformed keys default to the primary user profile.
        return ParsedComponentKey(
            componentKey = trimmed,
            userSerialNumber = PRIMARY_USER_SERIAL_NUMBER,
        )
    }

    fun baseKey(key: String): String = parse(key).componentKey

    fun userSerialNumber(key: String): Long = parse(key).userSerialNumber
}
