package com.ghm.personalgrowth.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.ghm.personalgrowth.Adaptors.FitnessTabAdapter
import com.ghm.personalgrowth.databinding.FragmentFitnessDashboardBinding
import com.google.android.material.tabs.TabLayoutMediator

class FitnessDashboardFragment : Fragment() {
    
    private var _binding: FragmentFitnessDashboardBinding? = null
    private val binding get() = _binding!!
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFitnessDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupTabs()
    }
    
    private fun setupTabs() {
        val fragments = listOf(
            OverviewTabFragment(),
            NutritionTabFragment(),
            WorkoutsTabFragment(),
            WellnessTabFragment(),
            AnalyticsTabFragment()
        )
        
        val tabTitles = listOf(
            "Overview",
            "Nutrition",
            "Workouts",
            "Wellness",
            "Analytics"
        )
        
        val adapter = FitnessTabAdapter(requireActivity(), fragments)
        binding.viewPager.adapter = adapter
        
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = tabTitles[position]
        }.attach()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

