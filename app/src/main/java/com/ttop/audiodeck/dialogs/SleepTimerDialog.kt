/*
 * Copyright (c) 2024 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.dialogs

import android.app.AlarmManager
import android.app.Dialog
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.provider.Settings
import android.util.TypedValue
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.slider.Slider
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.DialogSleepTimerBinding
import com.ttop.audiodeck.extensions.create
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.requireAlertDialog
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.service.MusicService
import com.ttop.audiodeck.service.constants.ServiceAction
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.viewmodels.player.PlayerViewModel
import org.koin.androidx.viewmodel.ext.android.activityViewModel

class SleepTimerDialog : DialogFragment() {

    private val playerViewModel: PlayerViewModel by activityViewModel()

    private val am: AlarmManager by lazy { requireContext().getSystemService()!! }
    private var _binding: DialogSleepTimerBinding? = null
    private val binding get() = _binding!!

    private lateinit var timerUpdater: TimerUpdater

    private var seekBarProgress = 0f

    override fun onDismiss(dialog: DialogInterface) {
        binding.slider.clearOnChangeListeners()
        binding.slider.clearOnSliderTouchListeners()
        super.onDismiss(dialog)
        timerUpdater.cancel()
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        seekBarProgress = Preferences.lastSleepTimerValue.toFloat()

        _binding = DialogSleepTimerBinding.inflate(layoutInflater).apply {
            shouldFinishLastSong.isChecked = Preferences.isSleepTimerFinishMusic
            slider.apply {
                value = seekBarProgress
                setLabelFormatter { value ->
                    value.toInt().toString()
                }
                addOnChangeListener { slider, value, _ ->
                    if (value < 1) {
                        slider.value = 1f
                    } else {
                        seekBarProgress = value
                        updateTimeDisplayTime()
                    }
                }
                addOnSliderTouchListener(object : Slider.OnSliderTouchListener {
                    override fun onStartTrackingTouch(slider: Slider) {
                        timerDisplay.animate()
                            .alpha(0f)
                            .setDuration(100)
                            .withEndAction { timerDisplay.isInvisible = true }
                    }

                    override fun onStopTrackingTouch(slider: Slider) {
                        timerDisplay.animate()
                            .alpha(1f)
                            .setDuration(150)
                            .withStartAction { timerDisplay.isInvisible = false }

                        Preferences.lastSleepTimerValue = slider.value.toInt()
                    }
                })
            }
        }

        val dialogTitle2 = TextView(requireContext())
        dialogTitle2.text = ContextCompat.getString(requireContext(), R.string.action_sleep_timer)
        dialogTitle2.setTextColor(requireActivity().primaryColor())
        dialogTitle2.setPadding(40, 30,0,0)
        dialogTitle2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 25f)

        updateTimeDisplayTime()
        timerUpdater = TimerUpdater()
        return MaterialAlertDialogBuilder(requireContext())
            .setCustomTitle(dialogTitle2)
            .setView(binding.root)
            .setPositiveButton(R.string.sleep_timer_set_action) { _: DialogInterface, _: Int ->
                Preferences.isSleepTimerFinishMusic = binding.shouldFinishLastSong.isChecked
                if (!am.canScheduleExactAlarms()) {
                    try {
                        startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                .setData(Uri.fromParts("package", requireContext().packageName, null))
                        )
                    } catch (_: ActivityNotFoundException) {}
                } else {
                    scheduleExactAlarm()
                }
            }
            .setNeutralButton(R.string.sleep_timer_cancel_current_timer) { _: DialogInterface, _: Int ->
                val previous = makeTimerPendingIntent(PendingIntent.FLAG_NO_CREATE)
                if (previous != null) {
                    val am = requireContext().getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    am.cancel(previous)
                    previous.cancel()

                    showToast(R.string.sleep_timer_canceled)
                }else {
                    dismiss()
                }

                if (playerViewModel.pendingQuit) {
                    playerViewModel.pendingQuit = false
                    showToast(R.string.sleep_timer_canceled)
                }
            }
            .create { dialog ->
                if (makeTimerPendingIntent(PendingIntent.FLAG_NO_CREATE) != null) {
                    dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setText(R.string.sleep_timer_cancel_current_timer)
                    timerUpdater.start()
                } else {
                    dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setText(R.string.close_action)
                }
                dialog.setCanceledOnTouchOutside(false)
            }
    }

    private fun scheduleExactAlarm() {
        val minutes = seekBarProgress.toInt()
        val pi = makeTimerPendingIntent(PendingIntent.FLAG_CANCEL_CURRENT)
        if (pi != null) {
            val nextSleepTimerElapsedTime = (SystemClock.elapsedRealtime() + minutes * 60 * 1000)
                .also { elapsed -> Preferences.nextSleepTimerElapsedRealTime = elapsed }

            am.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, nextSleepTimerElapsedTime, pi)
            showToast(resources.getString(R.string.sleep_timer_set, minutes))
        }
    }

    private fun updateTimeDisplayTime() {
        binding.timerDisplay.text = "${seekBarProgress.toInt()} min"
    }

    private fun makeTimerPendingIntent(flag: Int): PendingIntent? {
        return PendingIntent.getService(requireContext(), 0, makeTimerIntent(), flag or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun makeTimerIntent(): Intent {
        return Intent(activity, MusicService::class.java).apply {
            action = if (binding.shouldFinishLastSong.isChecked)
                ServiceAction.ACTION_PENDING_QUIT
            else ServiceAction.ACTION_QUIT
        }
    }

    private fun updateCancelButton() {
        if (playerViewModel.pendingQuit) {
            requireAlertDialog().getButton(DialogInterface.BUTTON_NEUTRAL)
                .setText(R.string.sleep_timer_cancel_current_timer)
        } else {
            requireAlertDialog().getButton(DialogInterface.BUTTON_NEUTRAL).isVisible = false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }

    private inner class TimerUpdater :
        CountDownTimer(Preferences.nextSleepTimerElapsedRealTime - SystemClock.elapsedRealtime(), 1000) {

        override fun onTick(millisUntilFinished: Long) {
            requireAlertDialog().getButton(DialogInterface.BUTTON_NEUTRAL).text =
                getString(R.string.sleep_timer_cancel_current_timer_x, millisUntilFinished.durationStr())
        }

        override fun onFinish() {
            updateCancelButton()
        }
    }

    companion object {
        private const val SCHEDULE_EXACT_ALARM_REQUEST = 200
    }
}