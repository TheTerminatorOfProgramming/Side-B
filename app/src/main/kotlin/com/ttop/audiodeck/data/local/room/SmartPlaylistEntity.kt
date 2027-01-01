package com.ttop.audiodeck.data.local.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistDefinition
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistMatchMode
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistRule
import com.ttop.audiodeck.data.model.smartplaylist.SmartPlaylistSortBy
import kotlinx.serialization.json.Json

@Entity(tableName = "smart_playlists")
data class SmartPlaylistEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "match_mode")
    val matchMode: String = SmartPlaylistMatchMode.ALL.name,
    @ColumnInfo(name = "rules_json")
    val rulesJson: String = "[]",
    @ColumnInfo(name = "sort_by")
    val sortBy: String = SmartPlaylistSortBy.DATE_ADDED_DESC.name,
    @ColumnInfo(name = "track_limit")
    val trackLimit: Int = 100,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDefinition(): SmartPlaylistDefinition {
        val parsedMode = runCatching { SmartPlaylistMatchMode.valueOf(matchMode) }
            .getOrDefault(SmartPlaylistMatchMode.ALL)
        val parsedSort = runCatching { SmartPlaylistSortBy.valueOf(sortBy) }
            .getOrDefault(SmartPlaylistSortBy.DATE_ADDED_DESC)
        val parsedRules = runCatching {
            smartPlaylistJson.decodeFromString<List<SmartPlaylistRule>>(rulesJson)
        }.getOrDefault(emptyList())

        return SmartPlaylistDefinition(
            id = id,
            name = name,
            matchMode = parsedMode,
            rules = parsedRules,
            sortBy = parsedSort,
            limit = trackLimit
        )
    }

    companion object {
        private val smartPlaylistJson = Json { ignoreUnknownKeys = true }

        fun fromDefinition(
            definition: SmartPlaylistDefinition,
            nowMillis: Long = System.currentTimeMillis(),
            existingCreatedAt: Long? = null
        ): SmartPlaylistEntity = SmartPlaylistEntity(
            id = definition.id,
            name = definition.name.trim(),
            matchMode = definition.matchMode.name,
            rulesJson = smartPlaylistJson.encodeToString(definition.rules),
            sortBy = definition.sortBy.name,
            trackLimit = definition.limit.coerceAtLeast(0),
            createdAt = existingCreatedAt ?: nowMillis,
            updatedAt = nowMillis
        )
    }
}
