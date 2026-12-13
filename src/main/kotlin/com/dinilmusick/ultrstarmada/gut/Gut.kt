package com.dinilmusick.ultrstarmada.gut

import kotlin.math.min
import kotlin.math.pow

data class GutError(
    val code: String,
    val message: String,
    val causeMessage: String? = null
)

sealed class GutResult<out T> {
    data class Ok<T>(val value: T) : GutResult<T>()
    data class Err(val error: GutError) : GutResult<Nothing>()

    val isOk: Boolean get() = this is Ok
    val isErr: Boolean get() = this is Err

    fun getOrNull(): T? = when (this) {
        is Ok -> value
        is Err -> null
    }

    fun errorOrNull(): GutError? = when (this) {
        is Ok -> null
        is Err -> error
    }

    inline fun <R> map(transform: (T) -> R): GutResult<R> = when (this) {
        is Ok -> Ok(transform(value))
        is Err -> this
    }

    inline fun <R> flatMap(transform: (T) -> GutResult<R>): GutResult<R> = when (this) {
        is Ok -> transform(value)
        is Err -> this
    }

    inline fun getOrElse(onError: (GutError) -> @UnsafeVariance T): T = when (this) {
        is Ok -> value
        is Err -> onError(error)
    }
}

object UrlValidator {
    fun validateHttps(rawUrl: String): GutResult<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return GutResult.Err(GutError("EMPTY_URL", "URL must not be empty"))
        }
        val lower = trimmed.lowercase()
        if (!lower.startsWith("https://")) {
            return GutResult.Err(GutError("INSECURE_SCHEME", "URL must use https:// scheme"))
        }
        val remainder = trimmed.substring(8)
        val authority = remainder.substringBefore('/').substringBefore('?').substringBefore('#')
        if (authority.isEmpty() || authority.contains('@') || authority.any { it.isWhitespace() }) {
            return GutResult.Err(GutError("INVALID_HOST", "URL must contain a valid HTTPS host"))
        }
        val host = authority.substringBefore(':')
        if (host.isEmpty() || host.startsWith('.') || host.endsWith('.')) {
            return GutResult.Err(GutError("INVALID_HOST", "URL host is malformed"))
        }
        return GutResult.Ok("https://" + remainder)
    }
}

data class Semver(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: String? = null
) : Comparable<Semver> {

    override fun compareTo(other: Semver): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)
        return when {
            preRelease == null && other.preRelease == null -> 0
            preRelease == null -> 1
            other.preRelease == null -> -1
            else -> preRelease.compareTo(other.preRelease)
        }
    }

    override fun toString(): String =
        if (preRelease.isNullOrBlank()) "$major.$minor.$patch" else "$major.$minor.$patch-$preRelease"

    companion object {
        private val SEMVER_REGEX = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)(?:-([0-9A-Za-z.-]+))?$")

        fun parse(raw: String): GutResult<Semver> {
            val match = SEMVER_REGEX.matchEntire(raw.trim())
                ?: return GutResult.Err(GutError("INVALID_SEMVER", "Invalid semver string: $raw"))
            val major = match.groupValues[1].toIntOrNull()
            val minor = match.groupValues[2].toIntOrNull()
            val patch = match.groupValues[3].toIntOrNull()
            if (major == null || minor == null || patch == null) {
                return GutResult.Err(GutError("INVALID_SEMVER", "Semver components out of range: $raw"))
            }
            val pre = match.groupValues[4].ifEmpty { null }
            return GutResult.Ok(Semver(major, minor, patch, pre))
        }
    }
}

data class BackoffPolicy(
    val baseDelayMs: Long = 500L,
    val maxDelayMs: Long = 30_000L,
    val factor: Double = 2.0,
    val jitterRatio: Double = 0.2
) {
    init {
        require(baseDelayMs >= 0L) { "baseDelayMs must be non-negative" }
        require(maxDelayMs >= baseDelayMs) { "maxDelayMs must be >= baseDelayMs" }
        require(factor >= 1.0) { "factor must be >= 1.0" }
        require(jitterRatio in 0.0..1.0) { "jitterRatio must be in [0.0, 1.0]" }
    }

    fun delayForAttempt(attempt: Int, randomUnit: Double = 0.5): Long {
        require(attempt >= 0) { "attempt must be non-negative" }
        val boundedUnit = randomUnit.coerceIn(0.0, 1.0)
        val raw = baseDelayMs.toDouble() * factor.pow(attempt.toDouble())
        val capped = min(raw, maxDelayMs.toDouble())
        val jitterOffset = capped * jitterRatio * ((boundedUnit * 2.0) - 1.0)
        return (capped + jitterOffset).toLong().coerceIn(0L, maxDelayMs)
    }
}

object GutStrings {
    fun isBlankOrEmpty(value: String?): Boolean = value == null || value.isBlank()

    fun truncate(value: String, maxLength: Int, ellipsis: String = "..."): String {
        require(maxLength >= 0) { "maxLength must be non-negative" }
        if (value.length <= maxLength) return value
        if (maxLength <= ellipsis.length) return ellipsis.take(maxLength)
        return value.take(maxLength - ellipsis.length) + ellipsis
    }

    fun slugify(value: String): String =
        value.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
}
