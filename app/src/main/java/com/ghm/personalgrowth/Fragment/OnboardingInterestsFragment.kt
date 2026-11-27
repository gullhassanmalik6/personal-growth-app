package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentOnboardingInterestsBinding
import com.ghm.personalgrowth.databinding.ItemOnboardingInterestBinding
import com.ghm.personalgrowth.viewmodel.OnboardingViewModel

class OnboardingInterestsFragment : Fragment() {

    private var _binding: FragmentOnboardingInterestsBinding? = null
    private val binding get() = _binding!!
    private val onboardingViewModel: OnboardingViewModel by lazy {
        ViewModelProvider(requireParentFragment())[OnboardingViewModel::class.java]
    }
    private val cards = mutableMapOf<String, ItemOnboardingInterestBinding>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingInterestsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val host = parentFragment as? OnboardingHost
        binding.skipButton.setOnClickListener { host?.skipOnboarding() }
        binding.topBackButton.setOnClickListener { host?.goToPrevious() }
        binding.backButton.setOnClickListener { host?.goToPrevious() }
        binding.nextButton.setOnClickListener { host?.goToNext() }

        fill(binding.gridFitness, FITNESS)
        fill(binding.gridWellness, WELLNESS)
        fill(binding.gridProductivity, PRODUCTIVITY)

        binding.selectAllFitness.setOnClickListener { toggleSection(FITNESS) }
        binding.selectAllWellness.setOnClickListener { toggleSection(WELLNESS) }
        binding.selectAllProductivity.setOnClickListener { toggleSection(PRODUCTIVITY) }
    }

    private fun fill(grid: GridLayout, items: List<Interest>) {
        val margin = dp(4)
        items.forEach { item ->
            val card = ItemOnboardingInterestBinding.inflate(layoutInflater, grid, false)
            card.interestIcon.setImageResource(item.icon)
            card.interestLabel.setText(item.label)
            card.interestCard.setOnClickListener {
                if (!onboardingViewModel.interests.add(item.key)) {
                    onboardingViewModel.interests.remove(item.key)
                }
                render(item.key)
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(margin, margin, margin, margin)
            }
            grid.addView(card.root, params)
            cards[item.key] = card
            render(item.key)
        }
    }

    private fun toggleSection(items: List<Interest>) {
        val keys = items.map { it.key }
        if (keys.all { onboardingViewModel.interests.contains(it) }) {
            keys.forEach { onboardingViewModel.interests.remove(it) }
        } else {
            keys.forEach { onboardingViewModel.interests.add(it) }
        }
        keys.forEach { render(it) }
    }

    private fun render(key: String) {
        val card = cards[key] ?: return
        val selected = onboardingViewModel.interests.contains(key)
        card.interestCard.strokeWidth = dp(if (selected) 2 else 1)
        card.interestCard.strokeColor = if (selected) BLUE else PgColors.borderSoft
        if (selected) {
            card.interestCheck.setBackgroundResource(R.drawable.bg_onboarding_check)
            card.interestCheck.backgroundTintList = ColorStateList.valueOf(BLUE)
            card.interestCheck.setImageResource(R.drawable.ic_splash_check)
            card.interestCheck.visibility = View.VISIBLE
        } else {
            card.interestCheck.backgroundTintList = null
            card.interestCheck.setImageDrawable(null)
            card.interestCheck.setBackgroundResource(R.drawable.bg_onboarding_ring_empty)
            card.interestCheck.visibility = View.VISIBLE
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        cards.clear()
        super.onDestroyView()
        _binding = null
    }

    private data class Interest(val key: String, val label: Int, val icon: Int)

    companion object {
        private const val BLUE = PgColors.blue

        private val FITNESS = listOf(
            Interest("workout_home", R.string.onboarding_interest_home, R.drawable.ic_goal_dumbbell),
            Interest("gym", R.string.onboarding_interest_gym, R.drawable.ic_interest_bench),
            Interest("steps", R.string.onboarding_interest_steps, R.drawable.ic_goal_shoe),
            Interest("nutrition", R.string.onboarding_interest_nutrition, R.drawable.ic_interest_bowl)
        )
        private val WELLNESS = listOf(
            Interest("sleep", R.string.onboarding_interest_sleep, R.drawable.ic_interest_bed),
            Interest("meditation", R.string.onboarding_interest_meditation, R.drawable.ic_interest_meditate),
            Interest("water", R.string.onboarding_interest_water, R.drawable.ic_interest_drop)
        )
        private val PRODUCTIVITY = listOf(
            Interest("tasks", R.string.onboarding_interest_tasks, R.drawable.ic_interest_tasks),
            Interest("schedule", R.string.onboarding_interest_schedule, R.drawable.ic_goal_calendar),
            Interest("habits", R.string.onboarding_interest_habits, R.drawable.ic_goal_target),
            Interest("reminders", R.string.onboarding_interest_reminders, R.drawable.ic_interest_bell)
        )
    }
}
