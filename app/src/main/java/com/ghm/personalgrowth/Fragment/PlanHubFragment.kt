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
import com.ghm.personalgrowth.Adaptors.PlanTabAdapter
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentPlanHubBinding

interface PlanModuleHost {
    fun openSection(index: Int)
}

class PlanHubFragment : Fragment(), PlanModuleHost {

    private var _binding: FragmentPlanHubBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlanHubBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.pager.adapter = PlanTabAdapter(this)
        binding.pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                styleTabs(position)
            }
        })
        binding.tabTasks.setOnClickListener { openSection(SECTION_TASKS) }
        binding.tabSchedule.setOnClickListener { openSection(SECTION_SCHEDULE) }
        val section = arguments?.getInt(ARG_SECTION) ?: SECTION_TASKS
        openSection(section)
    }

    override fun openSection(index: Int) {
        val safe = index.coerceIn(SECTION_TASKS, SECTION_SCHEDULE)
        if (binding.pager.currentItem != safe) {
            binding.pager.setCurrentItem(safe, false)
        }
        styleTabs(safe)
    }

    private fun styleTabs(selected: Int) {
        styleTab(binding.tabTasks, selected == SECTION_TASKS)
        styleTab(binding.tabSchedule, selected == SECTION_SCHEDULE)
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
        const val SECTION_TASKS = 0
        const val SECTION_SCHEDULE = 1
    }
}
