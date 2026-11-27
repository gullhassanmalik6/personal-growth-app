package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentOnboardingProfileBinding
import com.ghm.personalgrowth.viewmodel.OnboardingViewModel
import java.io.File

class OnboardingProfileFragment : Fragment() {

    private var _binding: FragmentOnboardingProfileBinding? = null
    private val binding get() = _binding!!
    private val onboardingViewModel: OnboardingViewModel by lazy {
        ViewModelProvider(requireParentFragment())[OnboardingViewModel::class.java]
    }

    private val pickPhoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            copyAvatar(uri)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val host = parentFragment as? OnboardingHost
        bindFields()
        binding.skipButton.setOnClickListener { host?.skipOnboarding() }
        binding.topBackButton.setOnClickListener { host?.goToPrevious() }
        binding.backButton.setOnClickListener { host?.goToPrevious() }
        binding.nextButton.setOnClickListener {
            if (isProfileValid()) {
                host?.goToNext()
            }
        }
        binding.rowName.setOnClickListener {
            editText(getString(R.string.onboarding_name), onboardingViewModel.name, InputType.TYPE_CLASS_TEXT) {
                onboardingViewModel.name = it.ifBlank { onboardingViewModel.name }
                bindFields()
            }
        }
        binding.rowAge.setOnClickListener {
            editText(getString(R.string.onboarding_age), onboardingViewModel.age, InputType.TYPE_CLASS_NUMBER) {
                if (it.toIntOrNull() != null) {
                    onboardingViewModel.age = it
                    bindFields()
                }
            }
        }
        binding.rowGender.setOnClickListener { pickGender() }
        binding.rowHeight.setOnClickListener {
            editText(getString(R.string.onboarding_height), onboardingViewModel.heightCm, InputType.TYPE_CLASS_NUMBER) {
                if (it.toIntOrNull() != null) {
                    onboardingViewModel.heightCm = it
                    bindFields()
                }
            }
        }
        binding.rowWeight.setOnClickListener {
            editText(getString(R.string.onboarding_weight), onboardingViewModel.weightKg, InputType.TYPE_CLASS_NUMBER) {
                if (it.toDoubleOrNull() != null) {
                    onboardingViewModel.weightKg = it
                    bindFields()
                }
            }
        }
        binding.avatarImage.setOnClickListener { pickPhoto.launch("image/*") }
        binding.cameraButton.setOnClickListener { pickPhoto.launch("image/*") }
        wireActivity()
        wireFocus()
    }

    private fun wireActivity() {
        val cards = listOf(
            Triple(binding.cardSedentary, binding.checkSedentary, "sedentary"),
            Triple(binding.cardLight, binding.checkLight, "light"),
            Triple(binding.cardModerate, binding.checkModerate, "moderate"),
            Triple(binding.cardVery, binding.checkVery, "very")
        )
        fun render() {
            cards.forEach { (card, check, key) ->
                val selected = onboardingViewModel.activityLevel == key
                card.strokeWidth = dp(if (selected) 2 else 1)
                card.strokeColor = if (selected) BLUE else PgColors.borderSoft
                if (selected) {
                    check.setBackgroundResource(R.drawable.bg_onboarding_check)
                    check.backgroundTintList = android.content.res.ColorStateList.valueOf(BLUE)
                    check.setImageResource(R.drawable.ic_splash_check)
                    check.visibility = View.VISIBLE
                } else {
                    check.visibility = View.GONE
                }
            }
        }
        render()
        cards.forEach { (card, _, key) ->
            card.setOnClickListener {
                onboardingViewModel.activityLevel = key
                render()
            }
        }
    }

    private fun wireFocus() {
        val chips = listOf(
            Triple(binding.chipLose, binding.checkChipLose, "lose_weight"),
            Triple(binding.chipMuscle, binding.checkChipMuscle, "build_muscle"),
            Triple(binding.chipFitness, binding.checkChipFitness, "improve_fitness"),
            Triple(binding.chipSleep, binding.checkChipSleep, "better_sleep"),
            Triple(binding.chipHabits, binding.checkChipHabits, "healthy_habits"),
            Triple(binding.chipProductive, binding.checkChipProductive, "more_productive")
        )
        fun render() {
            chips.forEach { (chip, check, key) ->
                val selected = onboardingViewModel.goals.contains(key)
                chip.background = chipBackground(selected)
                if (selected) {
                    check.setBackgroundResource(R.drawable.bg_onboarding_check)
                    check.backgroundTintList = android.content.res.ColorStateList.valueOf(BLUE)
                    check.setImageResource(R.drawable.ic_splash_check)
                    check.visibility = View.VISIBLE
                } else {
                    check.visibility = View.GONE
                }
            }
        }
        render()
        chips.forEach { (chip, _, key) ->
            chip.setOnClickListener {
                if (!onboardingViewModel.goals.add(key)) {
                    onboardingViewModel.goals.remove(key)
                }
                render()
            }
        }
    }

    private fun chipBackground(selected: Boolean): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(Color.WHITE)
            setStroke(dp(if (selected) 2 else 1), if (selected) BLUE else PgColors.borderSoft)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun bindFields() {
        val state = onboardingViewModel
        binding.textName.text = state.name
        binding.textAge.text = state.age
        binding.textGender.text = state.gender
        binding.textHeight.text = getString(R.string.onboarding_height_value, state.heightCm)
        binding.textWeight.text = getString(R.string.onboarding_weight_value, state.weightKg)
        val path = state.photoPath
        if (path != null) {
            BitmapFactory.decodeFile(path)?.let {
                binding.avatarImage.setPadding(0, 0, 0, 0)
                binding.avatarImage.setImageBitmap(it)
            }
        }
    }

    private fun isProfileValid(): Boolean {
        val age = onboardingViewModel.age.toIntOrNull()
        val height = onboardingViewModel.heightCm.toIntOrNull()
        val weight = onboardingViewModel.weightKg.toDoubleOrNull()
        val valid = age != null && age in 10..100 &&
            height != null && height in 80..250 &&
            weight != null && weight in 20.0..350.0 &&
            onboardingViewModel.name.isNotBlank()
        if (!valid) {
            Toast.makeText(requireContext(), R.string.onboarding_invalid_number, Toast.LENGTH_SHORT).show()
        }
        return valid
    }

    private fun editText(title: String, current: String, inputType: Int, onSave: (String) -> Unit) {
        val input = EditText(requireContext()).apply {
            setText(current)
            this.inputType = inputType
            setSelection(text.length)
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setView(input)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                onSave(input.text.toString().trim())
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun pickGender() {
        val options = resources.getStringArray(R.array.gender_options)
        val selected = options.indexOf(onboardingViewModel.gender).coerceAtLeast(0)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.onboarding_gender)
            .setSingleChoiceItems(options, selected) { dialog, which ->
                onboardingViewModel.gender = options[which]
                bindFields()
                dialog.dismiss()
            }
            .show()
    }

    private fun copyAvatar(uri: Uri) {
        val dest = File(requireContext().filesDir, "onboarding_avatar.jpg")
        requireContext().contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        }
        onboardingViewModel.photoPath = dest.absolutePath
        bindFields()
    }

    companion object {
        private const val BLUE = PgColors.blue
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
