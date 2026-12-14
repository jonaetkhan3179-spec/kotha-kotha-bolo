package com.example.core

import com.example.model.PaymentMethod
import java.util.Calendar
import java.util.Locale

enum class AboutMeValidationError {
    TOO_LONG,
    BAD_WORDS,
    PHONE_NUMBER,
    SOCIAL_LINK
}

object ContentValidator {
    private val badWords = listOf(
        "fuck", "shit", "bitch", "asshole", "porn", "sex", "nude", "xxx",
        "scam", "fraud", "magi", "khanki", "choda", "bal", "harami"
    )
    private val phoneRegex = Regex("(?:\\+?\\d[\\s\\-().]*){7,}")
    private val socialLinkRegex = Regex(
        "(https?://|www\\.|t\\.me|wa\\.me|facebook\\.com|fb\\.com|instagram\\.com|tiktok\\.com|snapchat\\.com|youtube\\.com|@\\w{3,})",
        RegexOption.IGNORE_CASE
    )
    private val mfsAlphanumeric10Regex = Regex("^[A-Za-z0-9]{10}$")
    private val rocketDigitsOnlyRegex = Regex("^[0-9]{6,20}$")
    private val generalRefRegex = Regex("^[A-Za-z0-9\\-_]{3,60}$")

    fun validateAboutMeError(text: String): AboutMeValidationError? {
        val trimmed = text.trim()
        if (trimmed.length > 200) {
            return AboutMeValidationError.TOO_LONG
        }
        val lower = trimmed.lowercase()
        if (badWords.any { word -> Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(lower) }) {
            return AboutMeValidationError.BAD_WORDS
        }
        if (phoneRegex.containsMatchIn(trimmed)) {
            return AboutMeValidationError.PHONE_NUMBER
        }
        if (socialLinkRegex.containsMatchIn(trimmed)) {
            return AboutMeValidationError.SOCIAL_LINK
        }
        return null
    }

    fun calculateAge(year: Int, month: Int, day: Int): Int {
        val today = Calendar.getInstance()
        val currentYear = today.get(Calendar.YEAR)
        val currentMonth = today.get(Calendar.MONTH) + 1
        val currentDay = today.get(Calendar.DAY_OF_MONTH)
        var age = currentYear - year
        if (currentMonth < month || (currentMonth == month && currentDay < day)) {
            age--
        }
        return age.coerceAtLeast(0)
    }

    /**
     * Validates TrxID per payment method and returns normalized uppercase TrxID,
     * or null when the format is invalid.
     */
    fun validateTrxId(method: PaymentMethod, rawTrxId: String): String? {
        val cleaned = rawTrxId.trim().replace(" ", "")
        if (cleaned.isEmpty()) return null
        val isValid = when (method) {
            PaymentMethod.BKASH,
            PaymentMethod.NAGAD,
            PaymentMethod.UPAY,
            PaymentMethod.MCASH,
            PaymentMethod.TAP -> mfsAlphanumeric10Regex.matches(cleaned)
            PaymentMethod.ROCKET -> rocketDigitsOnlyRegex.matches(cleaned)
            PaymentMethod.BANK,
            PaymentMethod.VISA,
            PaymentMethod.MASTERCARD -> generalRefRegex.matches(cleaned)
        }
        return if (isValid) cleaned.uppercase(Locale.US) else null
    }

    fun normalizeTrxKey(method: PaymentMethod, normalizedTrxId: String): String {
        val safeTrx = normalizedTrxId.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_\\-]"), "_")
        return "${method.code}_$safeTrx".take(128)
    }

    fun isValidSenderNumber(senderNumber: String): Boolean {
        val trimmed = senderNumber.trim()
        val digitCount = trimmed.count { it.isDigit() }
        return trimmed.length in 5..30 && digitCount >= 5
    }
}

