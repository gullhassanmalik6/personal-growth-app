package com.ghm.personalgrowth.Adaptors


import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.ghm.personalgrowth.Fragment.FitnessFragment
import com.ghm.personalgrowth.Fragment.GoalFragment
import com.ghm.personalgrowth.Fragment.TodoFragment

class ViewPagerAdapter(fragmentActivity: FragmentActivity) : FragmentStateAdapter(fragmentActivity) {
    private val fragments = listOf(
        TodoFragment(),
        GoalFragment(),
        FitnessFragment()
    )

    override fun getItemCount(): Int = fragments.size

    override fun createFragment(position: Int): Fragment = fragments[position]
}