package com.ghm.personalgrowth.Adaptors

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.ghm.personalgrowth.Fragment.FitnessOverviewFragment
import com.ghm.personalgrowth.Fragment.NutritionTabFragment
import com.ghm.personalgrowth.Fragment.WaterTabFragment
import com.ghm.personalgrowth.Fragment.WorkoutsTabFragment

class FitnessTabAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 4

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> FitnessOverviewFragment()
        1 -> WorkoutsTabFragment()
        2 -> NutritionTabFragment()
        else -> WaterTabFragment()
    }
}
