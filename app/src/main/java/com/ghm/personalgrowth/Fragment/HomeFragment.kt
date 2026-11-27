package com.ghm.personalgrowth.Fragment

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.Adaptors.ViewPagerAdapter
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentHomeBinding
import com.ghm.personalgrowth.viewmodel.FitnessViewModel
import com.ghm.personalgrowth.viewmodel.FitnessViewModelFactory
import com.ghm.personalgrowth.viewmodel.OnboardingViewModel
import kotlin.math.roundToInt

class HomeFragment : Fragment(), OnboardingHost {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val onboardingViewModel: OnboardingViewModel by lazy {
        ViewModelProvider(this)[OnboardingViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.viewPager.adapter = ViewPagerAdapter(this)
        binding.viewPager.isUserInputEnabled = false

        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (binding.viewPager.currentItem > 0) {
                        goToPrevious()
                    } else {
                        isEnabled = false
                        requireActivity().onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        )
    }

    override fun goToNext() {
        val pager = binding.viewPager
        val last = (pager.adapter?.itemCount ?: 1) - 1
        if (pager.currentItem < last) {
            pager.currentItem = pager.currentItem + 1
        } else {
            finishOnboarding()
        }
    }

    override fun goToPrevious() {
        val pager = binding.viewPager
        if (pager.currentItem > 0) {
            pager.currentItem = pager.currentItem - 1
        }
    }

    override fun skipOnboarding() {
        finishOnboarding()
    }

    private fun finishOnboarding() {
        val state = onboardingViewModel
        requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("name", state.name)
            .putStringSet("goals", state.goals.toSet())
            .putString("photo_path", state.photoPath)
            .putString("activity_level", state.activityLevel)
            .putStringSet("interests", state.interests.toSet())
            .putBoolean("completed", true)
            .apply()

        saveFitnessProfile(state)

        findNavController().navigate(
            R.id.action_homeFragment_to_mainhomeFragment,
            null,
            NavOptions.Builder().setPopUpTo(R.id.homeFragment, true).build()
        )
    }

    private fun saveFitnessProfile(state: OnboardingViewModel) {
        val age = state.age.toIntOrNull() ?: return
        val heightCm = state.heightCm.toIntOrNull() ?: return
        val weight = state.weightKg.toDoubleOrNull() ?: return
        if (age !in 10..100 || heightCm !in 80..250 || weight !in 20.0..350.0) return

        val totalInches = (heightCm / 2.54).roundToInt().coerceAtLeast(12)
        val feet = totalInches / 12
        val inches = totalInches % 12
        val database = (requireActivity().application as MyApp).fitnessDatabase
        val fitnessViewModel = ViewModelProvider(
            requireActivity(),
            FitnessViewModelFactory(database)
        )[FitnessViewModel::class.java]
        fitnessViewModel.calculateAndSaveBMI(
            age,
            state.gender,
            feet,
            inches,
            weight,
            activityLabel(state.activityLevel)
        )
    }

    private fun activityLabel(key: String): String = when (key) {
        "sedentary" -> "Sedentary (little or no exercise)"
        "moderate" -> "Moderately active (moderate exercise/sports 3-5 days/week)"
        "very" -> "Very active (hard exercise/sports 6-7 days a week)"
        else -> "Lightly active (light exercise/sports 1-3 days/week)"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val PREFS = "onboarding"
    }
}
