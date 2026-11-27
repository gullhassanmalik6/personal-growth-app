package com.ghm.personalgrowth.Adaptors

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.ghm.personalgrowth.Fragment.OnboardingDoneFragment
import com.ghm.personalgrowth.Fragment.OnboardingGoalsFragment
import com.ghm.personalgrowth.Fragment.OnboardingInterestsFragment
import com.ghm.personalgrowth.Fragment.OnboardingProfileFragment
import com.ghm.personalgrowth.Fragment.OnboardingWelcomeFragment

class ViewPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {
    override fun getItemCount(): Int = 5

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> OnboardingWelcomeFragment()
        1 -> OnboardingGoalsFragment()
        2 -> OnboardingProfileFragment()
        3 -> OnboardingInterestsFragment()
        else -> OnboardingDoneFragment()
    }
}
