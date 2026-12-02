package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.ghm.personalgrowth.Adaptors.WellnessTabAdapter
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentWellnessHubBinding

interface WellnessModuleHost {
    fun openSection(index: Int)
}

class WellnessHubFragment : Fragment(), WellnessModuleHost {

    private var _binding: FragmentWellnessHubBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWellnessHubBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.pager.adapter = WellnessTabAdapter(this)
        binding.pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                styleTabs(position)
            }
        })
        binding.tabSleep.setOnClickListener { openSection(SECTION_SLEEP) }
        binding.tabHabits.setOnClickListener { openSection(SECTION_HABITS) }
        binding.tabChallenges.setOnClickListener { openSection(SECTION_CHALLENGES) }
        val section = arguments?.getInt(ARG_SECTION)
            ?: arguments?.getInt("focus", SECTION_SLEEP)
            ?: SECTION_SLEEP
        openSection(section)
    }

    override fun openSection(index: Int) {
        val safe = index.coerceIn(SECTION_SLEEP, SECTION_CHALLENGES)
        if (binding.pager.currentItem != safe) {
            binding.pager.setCurrentItem(safe, false)
        }
        styleTabs(safe)
    }

    private fun styleTabs(selected: Int) {
        styleTab(binding.tabSleep, selected == SECTION_SLEEP)
        styleTab(binding.tabHabits, selected == SECTION_HABITS)
        styleTab(binding.tabChallenges, selected == SECTION_CHALLENGES)
    }

    private fun styleTab(tab: TextView, on: Boolean) {
        tab.setBackgroundResource(if (on) R.drawable.bg_fitness_tab_on else 0)
        tab.setTextColor(if (on) Color.WHITE else PgColors.navy)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_SECTION = "section"
        const val SECTION_SLEEP = 0
        const val SECTION_HABITS = 1
        const val SECTION_CHALLENGES = 2

        internal const val PREFS = "wellness_hub"
        internal const val KEY_SLEEP = "sleep_minutes"
        internal const val KEY_HABITS = "habits"
    }
}
