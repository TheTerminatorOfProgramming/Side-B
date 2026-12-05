package com.ttop.audiodeck.core.model.equalizer

import android.content.Context
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.audiodevice.AudioDeviceType
import com.ttop.audiodeck.extensions.utilities.DEFAULT_INFO_DELIMITER
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EqProfile(
    @SerialName("name")
    val name: String,
    @SerialName("levels")
    val levels: FloatArray,
    @SerialName("associations")
    val associations: Set<AudioDeviceType> = emptySet(),
    @SerialName("device_keys")
    val associatedDeviceKeys: Set<String> = emptySet(),
    val isCustom: Boolean = false,
    val isAutoEq: Boolean = false
) {

    val isValid: Boolean
        get() = name.isNotBlank() && levels.isNotEmpty()

    val numberOfBands: Int
        get() = levels.size

    fun resampleLevels(targetBands: Int): FloatArray {
        if (levels.isEmpty() || targetBands <= 0) return FloatArray(targetBands)
        if (levels.size == targetBands) return levels.copyOf()
        val result = FloatArray(targetBands)
        val srcSize = levels.size
        for (i in 0 until targetBands) {
            val srcPos = if (targetBands == 1) 0f else i.toFloat() * (srcSize - 1) / (targetBands - 1)
            val index = srcPos.toInt().coerceIn(0, srcSize - 1)
            val nextIndex = (index + 1).coerceIn(0, srcSize - 1)
            val fraction = srcPos - index
            result[i] = levels[index] * (1f - fraction) + levels[nextIndex] * fraction
        }
        return result
    }

    fun adaptToBandCount(targetBands: Int): EqProfile {
        if (numberOfBands == targetBands) return this
        return copy(levels = resampleLevels(targetBands))
    }

    fun getName(context: Context): String {
        if (isCustom && name == CUSTOM_PROFILE_NAME) {
            return context.getString(R.string.custom)
        }
        return name
    }

    fun getDescription(context: Context): String {
        val description = mutableListOf(context.getString(R.string.graphic_eq_band_count, numberOfBands))
        if (isAutoEq) {
            description.add(context.getString(R.string.autoeq_label))
        }
        if (isCustom && name != CUSTOM_PROFILE_NAME) {
            description.add(context.getString(R.string.custom))
        }
        return description.joinToString(DEFAULT_INFO_DELIMITER)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as EqProfile

        if (name != other.name) return false
        if (!levels.contentEquals(other.levels)) return false
        if (associations != other.associations) return false
        if (associatedDeviceKeys != other.associatedDeviceKeys) return false
        if (isCustom != other.isCustom) return false

        return true
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + levels.contentHashCode()
        result = 31 * result + associations.hashCode()
        result = 31 * result + associatedDeviceKeys.hashCode()
        result = 31 * result + isCustom.hashCode()
        return result
    }

    companion object {
        const val CUSTOM_PROFILE_NAME = "Custom"
    }
}