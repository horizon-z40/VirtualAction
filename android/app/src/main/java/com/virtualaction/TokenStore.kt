package com.virtualaction

import android.content.Context
import java.security.SecureRandom

object TokenStore {
    private const val PREFS_NAME = "virtual_action"
    private const val TOKEN_KEY = "token"
    private val random = SecureRandom()

    fun ensureToken(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(TOKEN_KEY, null)
        if (!existing.isNullOrBlank()) return existing
        return rotateToken(context)
    }

    fun token(context: Context): String = ensureToken(context)

    fun rotateToken(context: Context): String {
        val bytes = ByteArray(18)
        random.nextBytes(bytes)
        val token = bytes.joinToString(separator = "") { "%02x".format(it.toInt() and 0xff) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(TOKEN_KEY, token)
            .apply()
        return token
    }
}
