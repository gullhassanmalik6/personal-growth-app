package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.card.MaterialCardView
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentOnboardingGoalsBinding
import com.ghm.personalgrowth.viewmodel.OnboardingViewModel

class OnboardingGoalsFragment : Fragment() {

    private var _binding: FragmentOnboardingGoalsBinding? = null
    private val binding get() = _binding!!
    private val onboardingViewModel: OnboardingViewModel by lazy {
        ViewModelProvider(requireParentFragment())[OnboardingViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingGoalsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val host = parentFragment as? OnboardingHost
        binding.skipButton.setOnClickListener { host?.skipOnboarding() }
        binding.topBackButton.setOnClickListener { host?.goToPrevious() }
        binding.backButton.setOnClickListener { host?.goToPrevious() }
        binding.nextButton.setOnClickListener { host?.goToNext() }

        wire(binding.cardLoseWeight, binding.checkLoseWeight, "lose_weight", PgColors.success)
        wire(binding.cardBuildMuscle, binding.checkBuildMuscle, "build_muscle", PgColors.amber)
        wire(binding.cardImproveFitness, binding.checkImproveFitness, "improve_fitness", PgColors.sky)
        wire(binding.cardBetterSleep, binding.checkBetterSleep, "better_sleep", PgColors.purple)
        wire(binding.cardHealthyHabits, binding.checkHealthyHabits, "healthy_habits", PgColors.rose)
        wire(binding.cardProductive, binding.checkProductive, "more_productive", PgColors.indigo)
    }

    private fun wire(card: MaterialCardView, check: ImageView, key: String, accent: Int) {
        fun render() {
            val selected = onboardingViewModel.goals.contains(key)
            if (selected) {
                check.setBackgroundResource(R.drawable.bg_onboarding_check)
                check.backgroundTintList = ColorStateList.valueOf(accent)
                check.setImageResource(R.drawable.ic_splash_check)
            } else {
                check.backgroundTintList = null
                check.setImageDrawable(null)
                check.setBackgroundResource(R.drawable.bg_onboarding_ring_empty)
            }
        }
        render()
        card.setOnClickListener {
            if (!onboardingViewModel.goals.add(key)) {
                onboardingViewModel.goals.remove(key)
            }
            render()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
