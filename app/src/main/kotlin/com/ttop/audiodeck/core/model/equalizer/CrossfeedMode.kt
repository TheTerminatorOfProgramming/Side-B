package com.ttop.audiodeck.core.model.equalizer

import androidx.annotation.StringRes
import com.ttop.audiodeck.R
import kotlinx.serialization.Serializable

/**
 * BS2B (Bauer Stereophonic-to-Binaural) headphone crossfeed presets.
 *
 * Each active preset specifies a low-pass crossover frequency ([cutoffHz]) and the DC feed
 * attenuation between the direct channel and the opposite crossfed channel ([feedDb]).
 * Higher [feedDb] yields subtler crossfeed; lower [feedDb] yields stronger crossfeed.
 */
@Serializable
enum class CrossfeedMode(
    val cutoffHz: Int,
    val feedDb: Float,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int
) {
    Off(
        cutoffHz = 0,
        feedDb = 0f,
        titleRes = R.string.crossfeed_mode_off,
        descriptionRes = R.string.crossfeed_mode_off_desc
    ),
    Default(
        cutoffHz = 700,
        feedDb = 4.5f,
        titleRes = R.string.crossfeed_mode_default,
        descriptionRes = R.string.crossfeed_mode_default_desc
    ),
    CMoy(
        cutoffHz = 700,
        feedDb = 6.0f,
        titleRes = R.string.crossfeed_mode_cmoy,
        descriptionRes = R.string.crossfeed_mode_cmoy_desc
    ),
    JMeier(
        cutoffHz = 650,
        feedDb = 9.5f,
        titleRes = R.string.crossfeed_mode_jmeier,
        descriptionRes = R.string.crossfeed_mode_jmeier_desc
    );

    val isOn: Boolean
        get() = this != Off
}
