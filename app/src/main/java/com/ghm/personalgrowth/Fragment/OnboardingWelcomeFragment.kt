package com.ghm.personalgrowth.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.ghm.personalgrowth.databinding.FragmentOnboardingWelcomeBinding

class OnboardingWelcomeFragment : Fragment() {

    private var _binding: FragmentOnboardingWelcomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingWelcomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val host = parentFragment as? OnboardingHost
        binding.skipButton.setOnClickListener { host?.skipOnboarding() }
        binding.backButton.setOnClickListener { host?.goToPrevious() }
        binding.nextButton.setOnClickListener { host?.goToNext() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
