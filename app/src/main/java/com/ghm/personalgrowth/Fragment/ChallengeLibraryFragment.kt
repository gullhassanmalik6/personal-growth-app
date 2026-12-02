package com.ghm.personalgrowth.Fragment

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.ChallengeCardAdapter
import com.ghm.personalgrowth.Adaptors.ChallengeCardItems
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.challenges.ChallengeCatalog
import com.ghm.personalgrowth.challenges.ChallengeLabels
import com.ghm.personalgrowth.challenges.ChallengeLibraryItem
import com.ghm.personalgrowth.databinding.FragmentChallengeLibraryBinding
import com.ghm.personalgrowth.ui.PgColors
import com.ghm.personalgrowth.utils.UiStateViews
import com.ghm.personalgrowth.viewmodel.ChallengeViewModel
import com.ghm.personalgrowth.viewmodel.ChallengeViewModelFactory

class ChallengeLibraryFragment : Fragment() {

    private var _binding: FragmentChallengeLibraryBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ChallengeViewModel
    private lateinit var adapter: ChallengeCardAdapter

    private var all: List<ChallengeLibraryItem> = emptyList()
    private var query: String = ""
    /** Null means "All". */
    private var selectedCategory: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChallengeLibraryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val app = requireActivity().application as MyApp
        viewModel = ViewModelProvider(this, ChallengeViewModelFactory(app.fitnessDatabase))[ChallengeViewModel::class.java]

        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        adapter = ChallengeCardAdapter { item ->
            val userId = item.userChallengeId
            val templateId = item.templateId
            when {
                userId != null -> findNavController().navigate(
                    R.id.activeChallengeFragment,
                    Bundle().apply { putLong(ActiveChallengeFragment.ARG_USER_CHALLENGE_ID, userId) }
                )
                templateId != null -> findNavController().navigate(
                    R.id.challengeDetailFragment,
                    Bundle().apply { putString(ChallengeDetailFragment.ARG_TEMPLATE_ID, templateId) }
                )
            }
        }
        binding.challengeList.layoutManager = LinearLayoutManager(requireContext())
        binding.challengeList.adapter = adapter

        binding.searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString().orEmpty().trim()
                applyFilters()
            }
        })

        viewModel.library.observe(viewLifecycleOwner) { items ->
            all = items.orEmpty()
            buildChips()
            applyFilters()
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && ::viewModel.isInitialized) viewModel.loadLibrary()
    }

    private fun buildChips() {
        val current = _binding ?: return
        val present = all.map { it.template.category }.toSet()
        val keys = ChallengeCatalog.categories.filter { it in present } +
            present.filter { it !in ChallengeCatalog.categories }
        // A selected category may disappear after a reload; fall back to All.
        if (selectedCategory != null && selectedCategory !in keys) selectedCategory = null

        current.categoryChips.removeAllViews()
        current.categoryChips.addView(chip(getString(R.string.challenge_filter_all), selectedCategory == null) {
            selectedCategory = null
            buildChips()
            applyFilters()
        })
        keys.forEach { key ->
            current.categoryChips.addView(chip(ChallengeLabels.category(requireContext(), key), selectedCategory == key) {
                selectedCategory = key
                buildChips()
                applyFilters()
            })
        }
    }

    private fun chip(label: String, selected: Boolean, onClick: () -> Unit): TextView {
        return TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(36)
            ).apply { marginEnd = dp(8) }
            gravity = Gravity.CENTER
            minHeight = dp(36)
            setPadding(dp(16), 0, dp(16), 0)
            text = label
            textSize = 13f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setBackgroundResource(if (selected) R.drawable.bg_plan_chip_on else R.drawable.bg_plan_chip_off)
            setTextColor(if (selected) Color.WHITE else PgColors.navy)
            setOnClickListener { onClick() }
        }
    }

    private fun applyFilters() {
        val current = _binding ?: return
        val needle = query.lowercase()
        val filtered = all.filter { item ->
            val t = item.template
            (selectedCategory == null || t.category == selectedCategory) &&
                (needle.isEmpty() ||
                    t.title.lowercase().contains(needle) ||
                    t.description.lowercase().contains(needle) ||
                    ChallengeLabels.category(requireContext(), t.category).lowercase().contains(needle))
        }
        adapter.submitList(filtered.map { ChallengeCardItems.fromLibrary(requireContext(), it) })
        if (filtered.isEmpty() && all.isNotEmpty()) {
            current.challengeList.visibility = View.GONE
            UiStateViews.showEmpty(
                emptyRoot = current.stateEmpty.root,
                title = getString(R.string.challenge_library_empty_title),
                body = getString(R.string.challenge_library_empty_body)
            )
        } else {
            current.challengeList.visibility = View.VISIBLE
            UiStateViews.hideAll(current.stateEmpty.root, null, null)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
