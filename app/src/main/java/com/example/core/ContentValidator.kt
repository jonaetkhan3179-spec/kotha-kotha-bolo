package com.example.core

import java.util.Calendar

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

    fun validateAboutMe(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.length > 200) {
            return "About Me must be 200 characters or fewer"
        }
        val lower = trimmed.lowercase()
        if (badWords.any { word -> Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(lower) }) {
            return "About Me cannot contain bad or offensive words"
        }
        if (phoneRegex.containsMatchIn(trimmed)) {
            return "About Me cannot contain phone numbers"
        }
        if (socialLinkRegex.containsMatchIn(trimmed)) {
            return "About Me cannot contain social media links or handles"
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
}
