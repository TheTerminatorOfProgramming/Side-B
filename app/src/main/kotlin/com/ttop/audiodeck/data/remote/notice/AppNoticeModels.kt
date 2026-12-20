package com.ttop.audiodeck.data.remote.notice

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Serializable
data class AppNoticesPayload(
    val schemaVersion: Int = 1,
    val notices: List<AppNotice> = emptyList()
)

@Serializable
data class AppNotice(
    val id: String,
    val revision: Int = 1,
    val active: Boolean = true,
    val title: String,
    val message: String,
    val severity: String = "info",
    val publishedAt: String? = null,
    val minVersionCode: Int? = null,
    val maxVersionCode: Int? = null,
    val expiresAt: String? = null,
    val dismissible: Boolean = true,
    val actionLabel: String? = null,
    val actionUrl: String? = null
) {
    val parsedSeverity: AppNoticeSeverity
        get() = AppNoticeSeverity.fromWireValue(severity)

    fun dismissalKey(): String = "$id#$revision"
}

enum class AppNoticeSeverity(val sortOrder: Int) {
    Critical(0),
    Warning(1),
    Info(2),
    Resolved(3);

    companion object {
        fun fromWireValue(value: String?): AppNoticeSeverity {
            return when (value?.trim()?.lowercase()) {
                "critical", "error", "outage" -> Critical
                "warning", "warn", "degraded" -> Warning
                "resolved", "fixed", "ok" -> Resolved
                else -> Info
            }
        }
    }
}

val AppNoticeJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

object AppNoticeFilter {

    fun parseExpiresAtEpochMillis(raw: String?): Long? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return runCatching { Instant.parse(trimmed).toEpochMilli() }
            .recoverCatching {
                LocalDate.parse(trimmed)
                    .plusDays(1)
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
            }
            .getOrNull()
    }

    fun isSafeActionUrl(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val uri = URI(trimmed)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    fun selectApplicableNotices(
        notices: List<AppNotice>,
        currentVersionCode: Int,
        nowEpochMillis: Long,
        dismissedKeys: Set<String>,
        includeDismissed: Boolean
    ): List<AppNotice> {
        return notices
            .filter { notice ->
                if (!notice.active) return@filter false
                if (notice.id.isBlank() || notice.title.isBlank() || notice.message.isBlank()) {
                    return@filter false
                }
                if (notice.minVersionCode != null && currentVersionCode < notice.minVersionCode) {
                    return@filter false
                }
                if (notice.maxVersionCode != null && currentVersionCode > notice.maxVersionCode) {
                    return@filter false
                }
                val expiresAtMillis = parseExpiresAtEpochMillis(notice.expiresAt)
                if (expiresAtMillis != null && nowEpochMillis >= expiresAtMillis) {
                    return@filter false
                }
                if (!includeDismissed && notice.dismissible && notice.dismissalKey() in dismissedKeys) {
                    return@filter false
                }
                true
            }
            .sortedBy { it.parsedSeverity.sortOrder }
    }
}
