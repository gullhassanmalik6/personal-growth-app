package com.ghm.personalgrowth.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.Database.ChallengeCheckIn
import com.ghm.personalgrowth.Database.ChallengeSource
import com.ghm.personalgrowth.Database.ChallengeStatus
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.challenges.ChallengeLabels
import com.ghm.personalgrowth.challenges.ChallengeSummary
import com.ghm.personalgrowth.databinding.FragmentActiveChallengeBinding
import com.ghm.personalgrowth.ui.PgColors
import com.ghm.personalgrowth.viewmodel.ChallengeEvent
import com.ghm.personalgrowth.viewmodel.ChallengeViewModel
import com.ghm.personalgrowth.viewmodel.ChallengeViewModelFactory

class ActiveChallengeFragment : Fragment() {

    private var _binding: FragmentActiveChallengeBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ChallengeViewModel
    private var userChallengeId: Long = -1L

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentActiveChallengeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        userChallengeId = arguments?.getLong(ARG_USER_CHALLENGE_ID, -1L) ?: -1L
        val app = requireActivity().application as MyApp
        viewModel = ViewModelProvider(this, ChallengeViewModelFactory(app.fitnessDatabase))[ChallengeViewModel::class.java]

        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.checkInYes.setOnClickListener { submitCheckIn(true) }
        binding.checkInNo.setOnClickListener { submitCheckIn(false) }
        binding.completeButton.setOnClickListener {
            confirm(R.string.challenge_complete_title, R.string.challenge_complete_body) {
                viewModel.complete(userChallengeId)
            }
        }
        binding.abandonButton.setOnClickListener {
            confirm(R.string.challenge_abandon_title, R.string.challenge_abandon_body) {
                viewModel.abandon(userChallengeId)
            }
        }

        viewModel.summary.observe(viewLifecycleOwner) { summary ->
            if (summary == null) showNotFound() else bind(summary)
        }
        viewModel.checkIns.observe(viewLifecycleOwner) { bindHistory(it.orEmpty()) }
        viewModel.events.observe(viewLifecycleOwner) { event ->
            if (event == null) return@observe
            viewModel.consumeEvent()
            val message = when (event) {
                ChallengeEvent.CheckInSaved -> R.string.challenge_checkin_saved
                ChallengeEvent.CheckInRejected -> R.string.challenge_checkin_rejected
                is ChallengeEvent.StatusChanged -> when (event.newStatusAction) {
                    ChallengeViewModel.ACTION_PAUSE -> R.string.challenge_status_paused_toast
                    ChallengeViewModel.ACTION_RESUME -> R.string.challenge_status_resumed_toast
                    ChallengeViewModel.ACTION_ABANDON -> R.string.challenge_status_abandoned_toast
                    else -> R.string.challenge_status_completed_toast
                }
                else -> null
            }
            message?.let { Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show() }
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding == null || !::viewModel.isInitialized) return
        if (userChallengeId < 0) showNotFound() else viewModel.loadSummary(userChallengeId)
    }

    private fun showNotFound() {
        val current = _binding ?: return
        current.activeContent.visibility = View.GONE
        current.activeMessage.visibility = View.VISIBLE
    }

    private fun submitCheckIn(completed: Boolean) {
        val note = binding.checkInNote.text?.toString()?.trim().orEmpty()
        viewModel.checkIn(userChallengeId, completed, note.ifEmpty { null })
        binding.checkInNote.setText("")
    }

    private fun confirm(title: Int, body: Int, onConfirm: () -> Unit) {
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(body)
            .setPositiveButton(android.R.string.ok) { _, _ -> onConfirm() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun bind(summary: ChallengeSummary) {
        val b = _binding ?: return
        val c = summary.challenge
        b.activeMessage.visibility = View.GONE
        b.activeContent.visibility = View.VISIBLE
        b.activeScreenTitle.text = c.title

        b.dayLabel.text = if (summary.currentDay <= 0) {
            getString(R.string.challenge_active_not_started)
        } else {
            getString(R.string.challenge_active_day_of, summary.currentDay, c.durationDays)
        }
        b.statusBadge.text = when (c.status) {
            ChallengeStatus.ACTIVE -> getString(R.string.challenge_badge_active)
            ChallengeStatus.PAUSED -> getString(R.string.challenge_badge_paused)
            ChallengeStatus.COMPLETED -> getString(R.string.challenge_badge_completed)
            else -> getString(R.string.challenge_badge_abandoned)
        }
        b.progressBar.progress = summary.progressPercent
        b.progressPercent.text = getString(R.string.challenge_active_percent, summary.progressPercent)

        val unit = summary.template?.targetUnit
        val target = c.targetValue
        if (unit != null && target != null) {
            b.targetText.visibility = View.VISIBLE
            b.targetText.text = getString(R.string.challenge_active_target, ChallengeLabels.number(target), unit)
        } else {
            b.targetText.visibility = View.GONE
        }

        b.streakValue.text = summary.streak.toString()
        b.doneValue.text = getString(R.string.challenge_history_row_count, summary.completedCount, c.durationDays)
        b.remainingValue.text = summary.daysRemaining.toString()

        b.checkInPrompt.text = summary.template?.checkInPrompt.orEmpty()
        bindCheckIn(summary)

        val safety = summary.template?.safetyNotes.orEmpty()
        b.activeSafetyCard.visibility = if (safety.isBlank()) View.GONE else View.VISIBLE
        b.activeSafetyText.text = safety

        val running = c.status == ChallengeStatus.ACTIVE || c.status == ChallengeStatus.PAUSED
        b.manageCard.visibility = if (running) View.VISIBLE else View.GONE
        if (running) {
            val paused = c.status == ChallengeStatus.PAUSED
            b.pauseResumeButton.setText(if (paused) R.string.challenge_resume else R.string.challenge_pause)
            b.pauseResumeButton.setOnClickListener {
                if (paused) viewModel.resume(userChallengeId) else viewModel.pause(userChallengeId)
            }
        }
    }

    private fun bindCheckIn(summary: ChallengeSummary) {
        val b = _binding ?: return
        val today = summary.todayCheckIn
        b.checkInButtons.visibility = if (summary.canCheckIn) View.VISIBLE else View.GONE
        b.checkInNote.visibility = if (summary.canCheckIn) View.VISIBLE else View.GONE

        b.checkInStatus.text = when {
            today == null -> getString(R.string.challenge_checkin_today_none)
            today.completed -> getString(R.string.challenge_checkin_today_done)
            else -> getString(R.string.challenge_checkin_today_missed)
        }
        b.checkInStatus.setTextColor(
            when {
                today == null -> PgColors.muted
                today.completed -> PgColors.successDark
                else -> PgColors.navy
            }
        )

        val hint = when {
            !summary.canCheckIn && summary.challenge.status == ChallengeStatus.PAUSED ->
                getString(R.string.challenge_checkin_paused)
            !summary.canCheckIn -> getString(R.string.challenge_checkin_closed)
            today != null && today.source == ChallengeSource.WATER ->
                getString(R.string.challenge_checkin_auto, getString(R.string.challenge_source_water))
            today != null && today.source == ChallengeSource.HABIT ->
                getString(R.string.challenge_checkin_auto, getString(R.string.challenge_source_habit))
            else -> null
        }
        b.checkInHint.visibility = if (hint == null) View.GONE else View.VISIBLE
        b.checkInHint.text = hint
    }

    private fun bindHistory(checkIns: List<ChallengeCheckIn>) {
        val b = _binding ?: return
        b.historyList.removeAllViews()
        val recent = checkIns.sortedByDescending { it.dateString }.take(7)
        if (recent.isEmpty()) {
            b.historyList.addView(historyRow(getString(R.string.challenge_history_empty), PgColors.muted))
            return
        }
        recent.forEach { entry ->
            val state = getString(
                if (entry.completed) R.string.challenge_history_done else R.string.challenge_history_missed
            )
            b.historyList.addView(
                historyRow(
                    getString(R.string.challenge_history_row, entry.dateString, state),
                    if (entry.completed) PgColors.successDark else PgColors.text
                )
            )
        }
    }

    private fun historyRow(text: String, color: Int): TextView = TextView(requireContext()).apply {
        this.text = text
        setTextColor(color)
        textSize = 13f
        setPadding(0, (4 * resources.displayMetrics.density).toInt(), 0, (4 * resources.displayMetrics.density).toInt())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_USER_CHALLENGE_ID = "userChallengeId"
    }
}
