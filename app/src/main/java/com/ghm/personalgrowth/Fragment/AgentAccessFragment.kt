package com.ghm.personalgrowth.Fragment

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.agent.AgentAccess
import com.ghm.personalgrowth.databinding.FragmentAgentAccessBinding
import com.google.android.material.switchmaterial.SwitchMaterial

class AgentAccessFragment : Fragment() {

    private var _binding: FragmentAgentAccessBinding? = null
    private val binding get() = _binding!!

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshMicStatus() }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAgentAccessBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.accessBack.setOnClickListener { findNavController().navigateUp() }
        binding.requestMic.setOnClickListener {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
        binding.speakReplies.isChecked = AgentAccess.speakReplies(requireContext())
        binding.speakReplies.setOnCheckedChangeListener { _, checked ->
            AgentAccess.setSpeakReplies(requireContext(), checked)
        }
        renderModules()
        refreshMicStatus()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) refreshMicStatus()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun renderModules() {
        binding.moduleList.removeAllViews()
        val modules = listOf(
            AgentAccess.Module.PLAN to R.string.agent_module_plan,
            AgentAccess.Module.TASKS to R.string.agent_module_tasks,
            AgentAccess.Module.REMINDERS to R.string.agent_module_reminders,
            AgentAccess.Module.FITNESS to R.string.agent_module_fitness,
            AgentAccess.Module.STEPS to R.string.agent_module_steps,
            AgentAccess.Module.NUTRITION to R.string.agent_module_nutrition,
            AgentAccess.Module.SLEEP to R.string.agent_module_sleep,
            AgentAccess.Module.HABITS to R.string.agent_module_habits,
            AgentAccess.Module.CHALLENGES to R.string.agent_module_challenges
        )
        modules.forEach { (module, labelRes) ->
            val row = SwitchMaterial(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (8 * resources.displayMetrics.density).toInt() }
                text = getString(labelRes)
                isChecked = AgentAccess.isEnabled(requireContext(), module)
                setOnCheckedChangeListener { _, checked ->
                    AgentAccess.setEnabled(requireContext(), module, checked)
                }
            }
            binding.moduleList.addView(row)
        }
    }

    private fun refreshMicStatus() {
        val granted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        binding.micPermissionStatus.setText(
            if (granted) R.string.agent_mic_granted else R.string.agent_mic_denied
        )
        binding.requestMic.visibility = if (granted) View.GONE else View.VISIBLE
    }
}
