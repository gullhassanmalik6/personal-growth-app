package com.ghm.personalgrowth.Fragment

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.AgentMessageAdapter
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.agent.AgentAccess
import com.ghm.personalgrowth.agent.AgentOrchestrator
import com.ghm.personalgrowth.agent.AgentPendingAction
import com.ghm.personalgrowth.agent.AgentTurnOutcome
import com.ghm.personalgrowth.agent.AgentUiMessage
import com.ghm.personalgrowth.agent.AgentVoiceHelper
import com.ghm.personalgrowth.databinding.FragmentAiAgentBinding
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class AiAgentFragment : Fragment() {

    private var _binding: FragmentAiAgentBinding? = null
    private val binding get() = _binding!!
    private lateinit var orchestrator: AgentOrchestrator
    private lateinit var adapter: AgentMessageAdapter
    private var voice: AgentVoiceHelper? = null
    private val uiMessages = mutableListOf<AgentUiMessage>()
    private var pendingActions: List<AgentPendingAction> = emptyList()
    private var lastFailedText: String? = null

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoice()
        else Toast.makeText(requireContext(), R.string.agent_mic_denied, Toast.LENGTH_SHORT).show()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAiAgentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val db = (requireActivity().application as MyApp).fitnessDatabase
        orchestrator = AgentOrchestrator(requireContext().applicationContext, db)
        adapter = AgentMessageAdapter()
        binding.agentMessages.layoutManager = LinearLayoutManager(requireContext()).apply {
            stackFromEnd = true
        }
        binding.agentMessages.adapter = adapter

        binding.agentBack.setOnClickListener { findNavController().navigateUp() }
        binding.agentPermissions.setOnClickListener {
            findNavController().navigate(R.id.agentAccessFragment)
        }
        binding.agentSend.setOnClickListener { submitInput() }
        binding.agentMic.setOnClickListener { ensureMicThenListen() }
        binding.approvalApprove.setOnClickListener { approveFirstPending() }
        binding.approvalCancel.setOnClickListener { cancelPending() }

        voice = AgentVoiceHelper(
            context = requireContext(),
            onPartial = { text ->
                binding.agentDraftHint.visibility = View.VISIBLE
                binding.agentDraftHint.text = text
            },
            onFinal = { text ->
                binding.agentDraftHint.visibility = View.GONE
                binding.agentInput.setText(text)
                binding.agentInput.setSelection(text.length)
                Toast.makeText(requireContext(), R.string.agent_edit_transcript, Toast.LENGTH_SHORT).show()
            },
            onError = { msg ->
                setStatus(R.string.agent_status_ready)
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
            },
            onListeningChanged = { listening ->
                setStatus(if (listening) R.string.agent_status_listening else R.string.agent_status_ready)
            },
            onSpeakingChanged = { speaking ->
                if (speaking) setStatus(R.string.agent_status_speaking)
                else setStatus(R.string.agent_status_ready)
            }
        ).also { it.prepare() }

        arguments?.getString(ARG_PREFILL)?.takeIf { it.isNotBlank() }?.let {
            binding.agentInput.setText(it)
        }

        if (uiMessages.isEmpty()) {
            appendUi("assistant", getString(R.string.agent_welcome))
        }
    }

    override fun onDestroyView() {
        voice?.release()
        voice = null
        _binding = null
        super.onDestroyView()
    }

    private fun ensureMicThenListen() {
        val granted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) startVoice() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun startVoice() {
        voice?.startListening(Locale.getDefault())
    }

    private fun submitInput() {
        val text = binding.agentInput.text?.toString()?.trim().orEmpty()
        if (text.isBlank()) return
        binding.agentInput.setText("")
        sendText(text)
    }

    private fun sendText(text: String) {
        appendUi("user", text)
        setStatus(R.string.agent_status_processing)
        lastFailedText = text
        viewLifecycleOwner.lifecycleScope.launch {
            when (val outcome = orchestrator.sendUserMessage(text)) {
                is AgentTurnOutcome.Message -> {
                    lastFailedText = null
                    appendUi("assistant", outcome.text)
                    maybeSpeak(outcome.text)
                    hideApproval()
                }
                is AgentTurnOutcome.NeedsApproval -> {
                    lastFailedText = null
                    appendUi("assistant", outcome.assistantText)
                    maybeSpeak(outcome.assistantText)
                    showApproval(outcome.actions)
                }
                is AgentTurnOutcome.Error -> {
                    appendUi("assistant", outcome.text + "\n\n" + getString(R.string.agent_retry))
                    hideApproval()
                }
            }
            setStatus(R.string.agent_status_ready)
        }
    }

    private fun approveFirstPending() {
        val action = pendingActions.firstOrNull() ?: return
        setStatus(R.string.agent_status_processing)
        viewLifecycleOwner.lifecycleScope.launch {
            when (val outcome = orchestrator.approvePending(action)) {
                is AgentTurnOutcome.Message -> {
                    appendUi("assistant", outcome.text)
                    maybeSpeak(outcome.text)
                    hideApproval()
                }
                is AgentTurnOutcome.NeedsApproval -> {
                    appendUi("assistant", outcome.assistantText)
                    showApproval(outcome.actions)
                }
                is AgentTurnOutcome.Error -> {
                    appendUi("assistant", outcome.text)
                    hideApproval()
                }
            }
            setStatus(R.string.agent_status_ready)
        }
    }

    private fun cancelPending() {
        pendingActions.forEach { orchestrator.cancelPending(it) }
        hideApproval()
        appendUi("assistant", getString(R.string.agent_cancel))
        viewLifecycleOwner.lifecycleScope.launch {
            // Let the model continue after cancellation tool results.
            when (val outcome = orchestrator.sendUserMessage("I cancelled that. Continue without applying those changes.")) {
                is AgentTurnOutcome.Message -> appendUi("assistant", outcome.text)
                is AgentTurnOutcome.NeedsApproval -> {
                    appendUi("assistant", outcome.assistantText)
                    showApproval(outcome.actions)
                }
                is AgentTurnOutcome.Error -> appendUi("assistant", outcome.text)
            }
        }
    }

    private fun showApproval(actions: List<AgentPendingAction>) {
        pendingActions = actions
        val first = actions.first()
        binding.agentApprovalBar.visibility = View.VISIBLE
        binding.approvalTitle.text = first.title
        binding.approvalSummary.text = buildString {
            append(first.summary)
            if (actions.size > 1) append("\n(+${actions.size - 1} more)")
        }
    }

    private fun hideApproval() {
        pendingActions = emptyList()
        binding.agentApprovalBar.visibility = View.GONE
    }

    private fun appendUi(role: String, text: String) {
        uiMessages += AgentUiMessage(id = UUID.randomUUID().toString(), role = role, text = text)
        adapter.submitList(uiMessages.toList())
        binding.agentMessages.post {
            if (uiMessages.isNotEmpty()) {
                binding.agentMessages.scrollToPosition(uiMessages.lastIndex)
            }
        }
    }

    private fun maybeSpeak(text: String) {
        if (AgentAccess.speakReplies(requireContext())) {
            voice?.speak(text)
        }
    }

    private fun setStatus(res: Int) {
        binding.agentStatus.setText(res)
    }

    companion object {
        const val ARG_PREFILL = "prefill"
    }
}
