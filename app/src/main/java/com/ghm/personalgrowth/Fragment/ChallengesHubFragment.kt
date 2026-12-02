package com.ghm.personalgrowth.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.ChallengeCardAdapter
import com.ghm.personalgrowth.Adaptors.ChallengeCardItems
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentChallengesHubBinding
import com.ghm.personalgrowth.utils.UiStateViews
import com.ghm.personalgrowth.viewmodel.ChallengeViewModel
import com.ghm.personalgrowth.viewmodel.ChallengeViewModelFactory

/** Wellness tab: running challenges plus an entry point to the library. */
class ChallengesHubFragment : Fragment() {

    private var _binding: FragmentChallengesHubBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ChallengeViewModel
    private lateinit var adapter: ChallengeCardAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChallengesHubBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val app = requireActivity().application as MyApp
        viewModel = ViewModelProvider(this, ChallengeViewModelFactory(app.fitnessDatabase))[ChallengeViewModel::class.java]

        adapter = ChallengeCardAdapter { item ->
            item.userChallengeId?.let { openActive(it) }
        }
        binding.activeList.layoutManager = LinearLayoutManager(requireContext())
        binding.activeList.adapter = adapter
        binding.browseLibraryButton.setOnClickListener {
            findNavController().navigate(R.id.challengeLibraryFragment)
        }

        viewModel.ongoing.observe(viewLifecycleOwner) { list ->
            val current = _binding ?: return@observe
            val items = list.orEmpty().map { ChallengeCardItems.fromSummary(requireContext(), it) }
            adapter.submitList(items)
            if (items.isEmpty()) {
                current.activeList.visibility = View.GONE
                UiStateViews.showEmpty(
                    emptyRoot = current.activeEmpty.root,
                    title = getString(R.string.challenge_active_empty_title),
                    body = getString(R.string.challenge_active_empty_body)
                )
            } else {
                current.activeList.visibility = View.VISIBLE
                UiStateViews.hideAll(current.activeEmpty.root, null, null)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && ::viewModel.isInitialized) viewModel.loadOngoing()
    }

    private fun openActive(userChallengeId: Long) {
        findNavController().navigate(
            R.id.activeChallengeFragment,
            Bundle().apply { putLong(ActiveChallengeFragment.ARG_USER_CHALLENGE_ID, userChallengeId) }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
