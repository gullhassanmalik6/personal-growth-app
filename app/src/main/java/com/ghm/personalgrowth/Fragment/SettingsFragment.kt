package com.ghm.personalgrowth.Fragment

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.config.ApiConfig
import com.ghm.personalgrowth.databinding.FragmentSettingsBinding
import com.ghm.personalgrowth.utils.ReminderAlarms

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnBackSettings.setOnClickListener { findNavController().navigateUp() }
        binding.rowNotifications.setOnClickListener { openNotificationSettings() }
        binding.rowExactAlarms.setOnClickListener { openExactAlarmSettings() }
        binding.rowPrivacy.setOnClickListener {
            findNavController().navigate(R.id.privacyPolicyFragment)
        }
        bindFeatureStatus()
        bindExactAlarmRow()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            bindFeatureStatus()
            bindExactAlarmRow()
        }
    }

    private fun bindFeatureStatus() {
        binding.aiStatusText.setText(
            when {
                ApiConfig.hasAiProxy() -> R.string.settings_status_proxy
                ApiConfig.hasOpenAiKey() -> R.string.settings_status_available
                else -> R.string.settings_status_ai_missing
            }
        )
        binding.foodSearchStatusText.setText(
            when {
                ApiConfig.hasAiProxy() -> R.string.settings_status_proxy
                ApiConfig.hasEdamamKeys() -> R.string.settings_status_available
                else -> R.string.settings_status_edamam_missing
            }
        )

        val app = requireActivity().application as MyApp
        val helper = app.stepCounterHelper
        val permissionGranted = hasActivityRecognitionPermission()
        binding.stepsStatusText.setText(
            when {
                !helper.isStepCounterAvailable() -> R.string.settings_status_steps_unavailable
                !permissionGranted -> R.string.settings_status_steps_permission
                else -> R.string.settings_status_steps_active
            }
        )
    }

    private fun bindExactAlarmRow() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            binding.rowExactAlarms.visibility = View.GONE
            return
        }
        binding.rowExactAlarms.visibility = View.VISIBLE
        val allowed = ReminderAlarms.canScheduleExact(requireContext())
        binding.exactAlarmsStatusText.setText(
            if (allowed) R.string.settings_exact_alarms_allowed
            else R.string.settings_exact_alarms_needed
        )
    }

    private fun hasActivityRecognitionPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun openNotificationSettings() {
        val intent = Intent().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName)
            } else {
                action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                data = Uri.fromParts("package", requireContext().packageName, null)
            }
        }
        startActivity(intent)
    }

    private fun openExactAlarmSettings() {
        val intent = ReminderAlarms.exactAlarmSettingsIntent(requireContext())
            ?: Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", requireContext().packageName, null)
            }
        runCatching { startActivity(intent) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
