package com.ttop.audiodeck.ui.screen.permissions

import android.Manifest
import android.Manifest.permission.BLUETOOTH_CONNECT
import android.Manifest.permission.READ_MEDIA_IMAGES
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE
import android.text.SpannableStringBuilder.SPAN_INCLUSIVE_INCLUSIVE
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.activity.OnBackPressedCallback
import androidx.annotation.RequiresApi
import androidx.core.app.ActivityCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.core.view.isVisible
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.ActivityPermissionBinding
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.ui.component.base.AbsBaseActivity
import com.ttop.audiodeck.ui.component.views.PermissionView
import com.ttop.audiodeck.ui.screen.MainActivity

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
        binding.batteryOptimization.setButtonOnClickListener {
            if (!binding.batteryOptimization.isGranted()) {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                intent.data = ("package:" + applicationContext.packageName).toUri()
                startSettingsActivity(intent)
            }
        }
        if (binding.readImages.isVisible) {
            binding.readImages.setButtonOnClickListener {
                if (!binding.readImages.isGranted()) {
                    ActivityCompat.requestPermissions(this,
                        arrayOf(READ_MEDIA_IMAGES), PERMISSION_REQUEST)
                }
            }
        }
        if (binding.nearbyDevices.isVisible) {
            binding.nearbyDevices.setButtonOnClickListener {
                if (!binding.nearbyDevices.isGranted()) {
                    ActivityCompat.requestPermissions(this,
                        arrayOf(BLUETOOTH_CONNECT), BLUETOOTH_PERMISSION_REQUEST)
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
        binding.ringtone.setButtonOnClickListener {
            if (!binding.ringtone.isGranted()) {
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                intent.data = ("package:" + applicationContext.packageName).toUri()
                startSettingsActivity(intent)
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
        binding.nearbyDevices.isVisible = true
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

    private fun startSettingsActivity(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
        }
    }

    private fun checkPermissions() {
        val pm = getSystemService(POWER_SERVICE) as PowerManager

        binding.storageAccess.setGranted(hasPermissions())
        binding.ringtone.setGranted(canWriteSettings())
        binding.nearbyDevices.setGranted(hasNearbyDevicesPermission())
        binding.batteryOptimization.setGranted(pm.isIgnoringBatteryOptimizations(applicationContext.packageName))
        binding.scheduleExactAlarms.setGranted(canScheduleExactAlarms())
        binding.readImages.setGranted(hasReadImagesPermission())
        binding.finish.isEnabled = binding.storageAccess.isGranted() && binding.nearbyDevices.isGranted()
    }

    private fun hasNearbyDevicesPermission(): Boolean =
        checkSelfPermission(BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    private fun hasReadImagesPermission(): Boolean =
        checkSelfPermission(READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED

    private fun canScheduleExactAlarms(): Boolean =
        getSystemService<AlarmManager>()?.canScheduleExactAlarms() == true

    private fun canWriteSettings(): Boolean = Settings.System.canWrite(this)
}