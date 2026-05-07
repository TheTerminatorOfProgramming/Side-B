package com.ttop.audiodeck.ui.screen.permissions

import android.Manifest.permission.READ_MEDIA_IMAGES
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE
import android.text.SpannableStringBuilder.SPAN_INCLUSIVE_INCLUSIVE
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.activity.OnBackPressedCallback
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.ActivityPermissionBinding
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.ui.component.base.AbsBaseActivity
import com.ttop.audiodeck.ui.component.views.PermissionView
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class PermissionsActivity : AbsBaseActivity() {

    private var _binding: ActivityPermissionBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivityPermissionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupAppTitle()
        setupPermissionsVisibility()
        setupPermissionsOrder()

        binding.storageAccess.setButtonOnClickListener {
            requestPermissions()
        }
        if (binding.readImages.isVisible) {
            binding.readImages.setButtonOnClickListener {
                if (!binding.readImages.isGranted()) {
                    ActivityCompat.requestPermissions(this,
                        arrayOf(READ_MEDIA_IMAGES), PERMISSION_REQUEST)
                }
            }
        }
        if (binding.scheduleExactAlarms.isVisible) {
            binding.scheduleExactAlarms.setButtonOnClickListener {
                if (!binding.scheduleExactAlarms.isGranted()) {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                }
            }
        }
        binding.finish.setOnClickListener {
            if (hasPermissions()) {
                startActivity(
                    Intent(this, MainActivity::class.java)
                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                finish()
            }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finishAffinity()
                remove()
            }
        })

        binding.scrollerType.title.text = ContextCompat.getString(this, R.string.fast_scroller_title)

        binding.scrollerType.summary.text = ContextCompat.getString(this, R.string.use_fast_scroller_summary)

        binding.scrollerType.number.text = "4"

        binding.scrollerType.number.setTextColor(primaryColor())

        binding.scrollerType.switchWidget.isChecked = Preferences.useFastScroller

        binding.scrollerType.switchWidget.setOnCheckedChangeListener { _, isChecked ->
            Preferences.useFastScroller = isChecked
            binding.scrollerType.switchWidget.performHapticFeedback()
        }
    }

    override fun onResume() {
        super.onResume()
        checkPermissions()
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }

    private fun setupAppTitle() {
        val appName = getString(R.string.app_name).trim()
        val styledAppName = SpannableStringBuilder(getString(R.string.welcome_to_x, appName).trim()).apply {
            setSpan(StyleSpan(Typeface.BOLD), this.indexOf(appName), length, SPAN_INCLUSIVE_INCLUSIVE)
            setSpan(ForegroundColorSpan(primaryColor()), this.lastIndexOf(" "), length, SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        binding.welcomeLabel.text = styledAppName
    }

    private fun setupPermissionsVisibility() {
        binding.readImages.isVisible = true
        binding.scheduleExactAlarms.isVisible = true
    }

    private fun setupPermissionsOrder() {
        var order = 0
        for (i in 0 until binding.permissionsColumn.childCount) {
            val child = binding.permissionsColumn.getChildAt(i)
            if (child is PermissionView && child.isVisible) {
                child.setNumber(++order)
            }
        }
    }

    private fun checkPermissions() {
        binding.storageAccess.setGranted(hasPermissions())
        binding.scheduleExactAlarms.setGranted(canScheduleExactAlarms())
        binding.readImages.setGranted(hasReadImagesPermission())
        binding.finish.isEnabled = binding.storageAccess.isGranted() && binding.scheduleExactAlarms.isGranted()
    }

    private fun hasReadImagesPermission(): Boolean =
        checkSelfPermission(READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED

    private fun canScheduleExactAlarms(): Boolean =
        getSystemService<AlarmManager>()?.canScheduleExactAlarms() == true
}