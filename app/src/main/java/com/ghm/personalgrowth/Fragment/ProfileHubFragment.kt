package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.google.android.material.chip.Chip
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentProfileHubBinding
import com.ghm.personalgrowth.utils.AvatarLoader
import com.ghm.personalgrowth.viewmodel.FitnessViewModel
import com.ghm.personalgrowth.viewmodel.FitnessViewModelFactory
import kotlin.math.roundToInt

class ProfileHubFragment : Fragment() {

    private var _binding: FragmentProfileHubBinding? = null
    private val binding get() = _binding!!
    private lateinit var fitnessViewModel: FitnessViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileHubBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val app = requireActivity().application as MyApp
        fitnessViewModel = ViewModelProvider(
            this,
            FitnessViewModelFactory(app.fitnessDatabase)
        )[FitnessViewModel::class.java]

        bindIdentity()
        fitnessViewModel.userProfile.observe(viewLifecycleOwner) { profile ->
            val current = _binding ?: return@observe
            if (profile == null) {
                current.statAge.text = getString(R.string.profile_age_empty)
                current.statHeight.text = getString(R.string.profile_height_empty)
                current.statWeight.text = getString(R.string.profile_weight_empty)
                return@observe
            }
            val totalInches = profile.heightFeet * 12 + profile.heightInches
            val cm = (totalInches * 2.54).toInt()
            current.statAge.text = getString(R.string.profile_age, profile.age)
            current.statHeight.text = getString(R.string.profile_height, cm)
            current.statWeight.text = getString(R.string.profile_weight, profile.weight.toInt())
            current.activityValue.text = activityLabel(profile.activityLevel)
        }
        fitnessViewModel.loadUserProfile()

        binding.editProfileButton.setOnClickListener { showEditDialog() }
        binding.openFitnessButton.setOnClickListener {
            findNavController().navigate(R.id.fitnessDashboardFragment)
        }
        binding.openSettingsButton.setOnClickListener {
            findNavController().navigate(R.id.settingsFragment)
        }
        binding.openCoachButton.setOnClickListener {
            findNavController().navigate(R.id.aiCoachFragment)
        }
        binding.openPrivacyButton.setOnClickListener {
            findNavController().navigate(R.id.privacyPolicyFragment)
        }
        binding.shareAppButton.setOnClickListener {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, getString(R.string.share_app_message))
            }
            startActivity(Intent.createChooser(send, getString(R.string.share_app_chooser)))
        }
        binding.rateAppButton.setOnClickListener {
            val packageName = requireContext().packageName
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
            } catch (_: Exception) {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                    )
                )
            }
        }
    }

    private fun bindIdentity() {
        val prefs = requireContext().getSharedPreferences(HomeFragment.PREFS, Context.MODE_PRIVATE)
        val name = prefs.getString("name", null)?.takeIf { it.isNotBlank() }
            ?: getString(R.string.home_default_name)
        binding.profileName.text = name
        binding.activityValue.text = activityLabel(prefs.getString("activity_level", "light"))
        binding.profileAvatar.outlineProvider = ViewOutlineProvider.BACKGROUND
        binding.profileAvatar.clipToOutline = true
        binding.profileAvatar.setPadding(0, 0, 0, 0)
        AvatarLoader.load(binding.profileAvatar, prefs.getString("photo_path", null))
        fillChips(
            binding.goalChips,
            prefs.getStringSet("goals", emptySet()).orEmpty().map { goalLabel(it) }
        )
        fillChips(
            binding.interestChips,
            prefs.getStringSet("interests", emptySet()).orEmpty().map { interestLabel(it) }
        )
    }

    private fun showEditDialog() {
        val prefs = requireContext().getSharedPreferences(HomeFragment.PREFS, Context.MODE_PRIVATE)
        val profile = fitnessViewModel.userProfile.value
        val form = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
        }
        val nameField = EditText(requireContext()).apply {
            hint = getString(R.string.profile_name_hint)
            setText(prefs.getString("name", "").orEmpty())
        }
        val ageField = EditText(requireContext()).apply {
            hint = getString(R.string.profile_age_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(profile?.age?.toString().orEmpty())
        }
        val heightField = EditText(requireContext()).apply {
            hint = getString(R.string.profile_height_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            val cm = profile?.let { ((it.heightFeet * 12 + it.heightInches) * 2.54).roundToInt() }
            setText(cm?.toString().orEmpty())
        }
        val weightField = EditText(requireContext()).apply {
            hint = getString(R.string.profile_weight_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(profile?.weight?.toString().orEmpty())
        }
        val activityKeys = listOf("sedentary", "light", "moderate", "very")
        val activityLabels = activityKeys.map { activityLabel(it) }
        val activitySpinner = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                activityLabels
            )
            val current = profile?.activityLevel
                ?: prefs.getString("activity_level", "light")
                ?: "light"
            setSelection(activityKeys.indexOf(current).coerceAtLeast(0))
        }
        form.addView(nameField)
        form.addView(ageField)
        form.addView(heightField)
        form.addView(weightField)
        form.addView(activitySpinner)

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.profile_edit_title)
            .setView(form)
            .setPositiveButton(R.string.profile_save) { _, _ ->
                val name = nameField.text.toString().trim()
                val age = ageField.text.toString().toIntOrNull()
                val heightCm = heightField.text.toString().toIntOrNull()
                val weight = weightField.text.toString().toDoubleOrNull()
                val activity = activityKeys.getOrElse(activitySpinner.selectedItemPosition) { "light" }
                if (name.isBlank() || age == null || heightCm == null || weight == null ||
                    age !in 10..100 || heightCm !in 80..250 || weight !in 20.0..350.0
                ) {
                    Toast.makeText(requireContext(), R.string.profile_invalid, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                prefs.edit()
                    .putString("name", name)
                    .putString("activity_level", activity)
                    .apply()
                val gender = profile?.gender ?: "Other"
                fitnessViewModel.updateProfileBasics(age, gender, heightCm, weight, activity)
                bindIdentity()
                Toast.makeText(requireContext(), R.string.profile_saved, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun fillChips(group: com.google.android.material.chip.ChipGroup, labels: List<String>) {
        group.removeAllViews()
        val values = labels.filter { it.isNotBlank() }.ifEmpty { listOf(getString(R.string.profile_none)) }
        values.forEach { label ->
            group.addView(Chip(requireContext()).apply {
                text = label
                isCheckable = false
                isClickable = false
                setTextColor(PgColors.navy)
                chipBackgroundColor = android.content.res.ColorStateList.valueOf(PgColors.chipBg)
            })
        }
    }

    private fun activityLabel(key: String?): String {
        return when (key) {
            "sedentary" -> getString(R.string.onboarding_activity_sedentary)
            "moderate" -> getString(R.string.onboarding_activity_moderate)
            "very" -> getString(R.string.onboarding_activity_very)
            else -> getString(R.string.onboarding_activity_light)
        }
    }

    private fun goalLabel(key: String): String {
        return when (key) {
            "lose_weight" -> getString(R.string.profile_goal_lose)
            "build_muscle" -> getString(R.string.profile_goal_muscle)
            "improve_fitness" -> getString(R.string.profile_goal_fitness)
            "better_sleep" -> getString(R.string.profile_goal_sleep)
            "healthy_habits" -> getString(R.string.profile_goal_habits)
            "more_productive" -> getString(R.string.profile_goal_productive)
            else -> key
        }
    }

    private fun interestLabel(key: String): String {
        return when (key) {
            "workout_home" -> getString(R.string.onboarding_interest_home)
            "gym" -> getString(R.string.onboarding_interest_gym)
            "steps" -> getString(R.string.onboarding_interest_steps)
            "nutrition" -> getString(R.string.onboarding_interest_nutrition)
            "sleep" -> getString(R.string.onboarding_interest_sleep)
            "meditation" -> getString(R.string.onboarding_interest_meditation)
            "water" -> getString(R.string.onboarding_interest_water)
            "tasks" -> getString(R.string.onboarding_interest_tasks)
            "schedule" -> getString(R.string.onboarding_interest_schedule)
            "habits" -> getString(R.string.onboarding_interest_habits)
            "reminders" -> getString(R.string.onboarding_interest_reminders)
            else -> key
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
