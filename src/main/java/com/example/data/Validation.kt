package com.example.data

import java.net.URI
import java.text.NumberFormat
import java.util.Calendar
import java.util.Currency
import java.util.Locale
import java.util.TimeZone

object Validation {
    private val handleRegex = Regex("^[a-z0-9_]+$")
    private val languageRegex = Regex("^[a-z]{2}(?:-[a-z]{2})?$", RegexOption.IGNORE_CASE)
    private val currencyRegex = Regex("^[A-Z]{3}$")
    private val controlCharRegex = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")

    fun requiredText(value: String, field: String, max: Int): String {
        val trimmed = value.trim()
        require(trimmed.isNotEmpty() && trimmed.length <= max) {
            "$field is required and must be at most $max characters."
        }
        return trimmed
    }

    fun optionalText(value: String, field: String, max: Int): String {
        val trimmed = value.trim()
        require(trimmed.length <= max) {
            "$field must be at most $max characters."
        }
        return trimmed
    }

    fun validateHandle(raw: String): String {
        val normalized = requiredText(raw, "Channel handle", 30).removePrefix("@").lowercase(Locale.ROOT)
        require(handleRegex.matches(normalized)) {
            "Channel handle may contain only lowercase letters, numbers and underscores."
        }
        return normalized
    }

    fun validateHttpsUrl(raw: String, field: String): String {
        val trimmed = requiredText(raw, field, 2048)
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            throw IllegalArgumentException("$field must be a valid HTTPS URL.")
        }
        require(uri.scheme?.equals("https", ignoreCase = true) == true && !uri.host.isNullOrBlank()) {
            "$field must use HTTPS."
        }
        return trimmed
    }

    fun optionalHttpsUrl(raw: String, field: String): String {
        if (raw.isBlank()) return ""
        return validateHttpsUrl(raw, field)
    }

    fun normalizeLanguage(raw: String): String {
        val trimmed = optionalText(raw, "Language", 5)
        if (trimmed.isEmpty()) return ""
        require(languageRegex.matches(trimmed)) {
            "Language must use an ISO 639-1 code (e.g. en or en-US)."
        }
        val parts = trimmed.split("-")
        return parts[0].lowercase(Locale.ROOT) + (parts.getOrNull(1)?.let { "-${it.uppercase(Locale.ROOT)}" } ?: "")
    }

    fun normalizeTags(raw: String): List<String> =
        raw.split(",")
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .map { it.take(30) }
            .distinct()
            .take(10)

    fun validateChatBody(raw: String): String {
        val trimmed = requiredText(raw, "Message", 500)
        require(!controlCharRegex.containsMatchIn(trimmed)) {
            "Messages cannot contain control characters."
        }
        return trimmed
    }

    fun validateCurrency(raw: String): String {
        val code = raw.trim().uppercase(Locale.ROOT).ifEmpty { "USD" }
        require(currencyRegex.matches(code)) {
            "Song-request currency must be a three-letter currency code."
        }
        return code
    }

    fun isMediaRightsCurrent(media: MediaItem, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!media.rightsVerified || !media.rightsTerritories.contains("WORLDWIDE")) return false
        val expiry = media.rightsValidUntil ?: return true
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = expiry
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis >= nowMs
    }

    fun isContentRatingAllowed(rating: String, preference: ViewerPreference): Boolean {
        if (rating == "Unrated") return !preference.hideUnrated
        val index = ContentRatings.ordered.indexOf(rating)
        val maxIndex = ContentRatings.ordered.indexOf(preference.maxContentRating)
        return index in 0..maxIndex
    }

    fun isRatingWithinFilter(rating: String, selectedMax: String, hideUnrated: Boolean): Boolean {
        if (rating == "Unrated") return !hideUnrated
        if (selectedMax == "all") return true
        if (selectedMax == "Unrated") return rating == "Unrated"
        val index = ContentRatings.ordered.indexOf(rating)
        val maxIndex = ContentRatings.ordered.indexOf(selectedMax)
        return index in 0..maxIndex
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hrs > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.ROOT, "%d:%02d", mins, secs)
        }
    }

    fun formatMinorAmount(amountMinor: Long, currencyCode: String): String {
        val code = if (currencyRegex.matches(currencyCode)) currencyCode else "USD"
        return try {
            val currency = Currency.getInstance(code)
            val fraction = currency.defaultFractionDigits.coerceAtLeast(0)
            val divisor = Math.pow(10.0, fraction.toDouble())
            val fmt = NumberFormat.getCurrencyInstance().apply {
                this.currency = currency
                maximumFractionDigits = fraction
                minimumFractionDigits = fraction
            }
            fmt.format(amountMinor / divisor)
        } catch (_: Exception) {
            String.format(Locale.ROOT, "%.2f %s", amountMinor / 100.0, code)
        }
    }

    fun formatRelativeTime(timestampMs: Long): String {
        val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60 -> "Just now"
            diffSec < 3600 -> "${diffSec / 60}m ago"
            diffSec < 86400 -> "${diffSec / 3600}h ago"
            diffSec < 604800 -> "${diffSec / 86400}d ago"
            else -> "${diffSec / 604800}w ago"
        }
    }
}
