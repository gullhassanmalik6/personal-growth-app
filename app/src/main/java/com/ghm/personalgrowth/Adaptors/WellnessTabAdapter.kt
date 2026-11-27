package com.ghm.personalgrowth.Adaptors

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.ghm.personalgrowth.Fragment.HabitsDashboardFragment
import com.ghm.personalgrowth.Fragment.SleepDashboardFragment

class WellnessTabAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> SleepDashboardFragment()
        else -> HabitsDashboardFragment()
    }
}
