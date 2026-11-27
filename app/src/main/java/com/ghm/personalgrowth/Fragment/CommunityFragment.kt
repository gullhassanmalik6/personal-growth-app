package com.ghm.personalgrowth.Fragment

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentCommunityBinding

/**
 * Local community screen. Circle membership is stored on-device for now;
 * sync will move to Firebase later.
 */
class CommunityFragment : Fragment() {

    private var _binding: FragmentCommunityBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCommunityBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        bindJoin(binding.joinMorning, KEY_MORNING)
        bindJoin(binding.joinMindful, KEY_MINDFUL)
        bindJoin(binding.joinHabits, KEY_HABITS)
    }

    private fun bindJoin(button: TextView, key: String) {
        renderJoin(button, prefs().getBoolean(key, false))
        button.setOnClickListener {
            val next = !prefs().getBoolean(key, false)
            prefs().edit().putBoolean(key, next).apply()
            renderJoin(button, next)
        }
    }

    private fun renderJoin(button: TextView, joined: Boolean) {
        button.setText(if (joined) R.string.community_joined else R.string.community_join)
        button.alpha = if (joined) 0.75f else 1f
    }

    private fun prefs() =
        requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val PREFS = "community_local"
        private const val KEY_MORNING = "circle_morning"
        private const val KEY_MINDFUL = "circle_mindful"
        private const val KEY_HABITS = "circle_habits"
    }
}
