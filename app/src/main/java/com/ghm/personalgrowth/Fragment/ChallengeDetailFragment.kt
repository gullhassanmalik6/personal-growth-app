package com.ghm.personalgrowth.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.Database.ChallengeTemplate
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.challenges.ChallengeCatalog
import com.ghm.personalgrowth.challenges.ChallengeLabels
import com.ghm.personalgrowth.challenges.ChallengeRepository
import com.ghm.personalgrowth.databinding.FragmentChallengeDetailBinding
import com.ghm.personalgrowth.viewmodel.ChallengeEvent
import com.ghm.personalgrowth.viewmodel.ChallengeViewModel
import com.ghm.personalgrowth.viewmodel.ChallengeViewModelFactory

class ChallengeDetailFragment : Fragment() {

    private var _binding: FragmentChallengeDetailBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ChallengeViewModel
    private var template: ChallengeTemplate? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChallengeDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val app = requireActivity().application as MyApp
        viewModel = ViewModelProvider(this, ChallengeViewModelFactory(app.fitnessDatabase))[ChallengeViewModel::class.java]
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.startButton.setOnClickListener { onStartClicked() }
        binding.safetyAck.setOnCheckedChangeListener { _, _ -> updateStartEnabled() }

        viewModel.template.observe(viewLifecycleOwner) { loaded ->
            template = loaded
            if (loaded == null) showNotFound() else bind(loaded)
        }
        viewModel.events.observe(viewLifecycleOwner) { event ->
            when (event) {
                is ChallengeEvent.Started -> {
                    viewModel.consumeEvent()
                    Toast.makeText(requireContext(), R.string.challenge_started, Toast.LENGTH_SHORT).show()
                    findNavController().navigate(
                        R.id.activeChallengeFragment,
                        Bundle().apply {
                            putLong(ActiveChallengeFragment.ARG_USER_CHALLENGE_ID, event.userChallengeId)
                        },
                        NavOptions.Builder().setPopUpTo(R.id.challengeDetailFragment, true).build()
                    )
                }
                ChallengeEvent.StartFailed -> {
                    viewModel.consumeEvent()
                    binding.startButton.isEnabled = true
                    Toast.makeText(requireContext(), R.string.challenge_start_failed, Toast.LENGTH_SHORT).show()
                }
                else -> Unit
            }
        }

        val id = arguments?.getString(ARG_TEMPLATE_ID)
        if (id.isNullOrBlank()) showNotFound() else viewModel.loadTemplate(id)
    }

    private fun showNotFound() {
        val current = _binding ?: return
        current.detailContent.visibility = View.GONE
        current.detailMessage.visibility = View.VISIBLE
    }

    private fun bind(t: ChallengeTemplate) {
        val current = _binding ?: return
        current.detailMessage.visibility = View.GONE
        current.detailContent.visibility = View.VISIBLE
        current.detailChallengeTitle.text = t.title
        current.detailMeta.text = ChallengeLabels.meta(requireContext(), t.category, t.durationDays, t.difficulty)
        current.detailDescription.text = t.description
        current.detailInstructions.text = t.instructions
        current.detailBenefits.text = t.benefits

        val hasSafety = t.safetyNotes.isNotBlank()
        current.safetyCard.visibility = if (hasSafety) View.VISIBLE else View.GONE
        current.detailSafety.text = t.safetyNotes

        // Target (hydration litres, meditation minutes, deep-work hours, ...).
        val unit = t.targetUnit
        if (ChallengeCatalog.isTargetEditable(t) && unit != null) {
            current.targetSection.visibility = View.VISIBLE
            current.targetLabel.text = getString(R.string.challenge_detail_target_label, unit)
            if (current.targetInput.text.isNullOrBlank()) {
                t.defaultTargetValue?.let { current.targetInput.setText(ChallengeLabels.number(it)) }
            }
        } else {
            current.targetSection.visibility = View.GONE
        }
        current.waterNote.visibility =
            if (t.integrationKey == ChallengeCatalog.INTEGRATION_WATER) View.VISIBLE else View.GONE

        val durationEditable = ChallengeCatalog.isDurationEditable(t.id)
        current.durationSection.visibility = if (durationEditable) View.VISIBLE else View.GONE
        if (durationEditable && current.durationInput.text.isNullOrBlank()) {
            current.durationInput.setText(t.durationDays.toString())
        }

        val habitOffered = ChallengeCatalog.supportsLinkedHabit(t.integrationKey)
        current.habitSwitch.visibility = if (habitOffered) View.VISIBLE else View.GONE
        if (habitOffered && savedHabitDefault == null) {
            // Meditation is tracked through habits, so default it on; journaling stays opt-in.
            savedHabitDefault = t.integrationKey == ChallengeCatalog.INTEGRATION_HABIT
            current.habitSwitch.isChecked = savedHabitDefault == true
        }

        val needsAck = ChallengeCatalog.requiresSafetyAcknowledgement(t.id)
        current.safetyAck.visibility = if (needsAck) View.VISIBLE else View.GONE
        updateStartEnabled()
    }

    private var savedHabitDefault: Boolean? = null

    private fun updateStartEnabled() {
        val current = _binding ?: return
        val t = template ?: return
        val needsAck = ChallengeCatalog.requiresSafetyAcknowledgement(t.id)
        val enabled = !needsAck || current.safetyAck.isChecked
        current.startButton.isEnabled = enabled
        current.startButton.alpha = if (enabled) 1f else 0.5f
    }

    private fun onStartClicked() {
        val current = _binding ?: return
        val t = template ?: return

        var target: Double? = null
        if (ChallengeCatalog.isTargetEditable(t)) {
            target = current.targetInput.text.toString().trim().replace(',', '.').toDoubleOrNull()
            if (target == null || target <= 0.0) {
                current.targetInput.error = getString(R.string.challenge_detail_invalid_target)
                return
            }
        }
        var duration: Int? = null
        if (ChallengeCatalog.isDurationEditable(t.id)) {
            duration = current.durationInput.text.toString().trim().toIntOrNull()
            if (duration == null ||
                duration < ChallengeRepository.MIN_DURATION ||
                duration > ChallengeRepository.MAX_DURATION
            ) {
                current.durationInput.error = getString(R.string.challenge_detail_invalid_duration)
                return
            }
        }
        val createHabit = current.habitSwitch.visibility == View.VISIBLE && current.habitSwitch.isChecked
        current.startButton.isEnabled = false
        viewModel.start(t.id, target, createHabit, duration)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_TEMPLATE_ID = "templateId"
    }
}
