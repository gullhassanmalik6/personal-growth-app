package com.ghm.personalgrowth.Adaptors

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.ghm.personalgrowth.Fragment.Timetable_mainFragment
import com.ghm.personalgrowth.Fragment.Todo_mainFragment

class PlanTabAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> Todo_mainFragment()
        else -> Timetable_mainFragment()
    }
}
