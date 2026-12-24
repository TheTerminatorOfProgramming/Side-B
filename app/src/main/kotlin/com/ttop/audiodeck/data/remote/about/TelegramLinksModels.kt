package com.ttop.audiodeck.data.remote.about

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI
import java.util.Locale

@Serializable
data class TelegramLinksPayload(
    val schemaVersion: Int = 1,
    val links: List<TelegramLink> = emptyList()
)

@Serializable
data class TelegramLink(
    val label: String,
    val url: String,
    val subtitle: String? = null,
    val active: Boolean = true
)

val TelegramLinksJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

object TelegramLinksParser {

    private val ALLOWED_TELEGRAM_HOSTS = setOf(
        "t.me",
        "www.t.me",
        "telegram.me",
        "www.telegram.me",
        "telegram.dog",
        "www.telegram.dog"
    )

    fun isValidTelegramUrl(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val uri = URI(trimmed)
            val host = uri.host?.lowercase(Locale.ROOT) ?: return false
            val path = uri.path?.trim('/').orEmpty()
            uri.scheme.equals("https", ignoreCase = true) &&
                host in ALLOWED_TELEGRAM_HOSTS &&
                path.isNotEmpty()
        }.getOrDefault(false)
    }

    fun sanitizeLinks(links: List<TelegramLink>): List<TelegramLink> {
        val seenUrls = HashSet<String>()
        return links.mapNotNull { link ->
            if (!link.active) return@mapNotNull null
            val label = link.label.trim()
            val url = link.url.trim()
            if (label.isEmpty() || !isValidTelegramUrl(url)) return@mapNotNull null

            val normalizedKey = normalizeDedupKey(url)
            if (!seenUrls.add(normalizedKey)) return@mapNotNull null

            val subtitle = link.subtitle?.trim()?.takeIf { it.isNotEmpty() }
            TelegramLink(
                label = label,
                url = url,
                subtitle = subtitle,
                active = true
            )
        }
    }

    fun parsePayload(rawJson: String?): List<TelegramLink> {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val payload = TelegramLinksJson.decodeFromString<TelegramLinksPayload>(trimmed)
            sanitizeLinks(payload.links)
        }.getOrDefault(emptyList())
    }

    fun encodePayload(links: List<TelegramLink>): String {
        return TelegramLinksJson.encodeToString(
            TelegramLinksPayload(
                schemaVersion = 1,
                links = sanitizeLinks(links)
            )
        )
    }

    private fun normalizeDedupKey(url: String): String {
        return runCatching {
            val uri = URI(url)
            val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
            val path = uri.path?.trimEnd('/').orEmpty()
            val query = uri.rawQuery?.let { "?$it" }.orEmpty()
            "https://$host$path$query"
        }.getOrDefault(url)
    }
}
