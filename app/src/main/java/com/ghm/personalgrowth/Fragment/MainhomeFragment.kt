package com.ghm.personalgrowth.Fragment

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.ghm.personalgrowth.Activities.MainActivity
import com.ghm.personalgrowth.Adaptors.CardAdapter
import com.ghm.personalgrowth.CustomLinearLayoutManager
import com.ghm.personalgrowth.databinding.FragmentMainhomeBinding
import com.ghm.personalgrowth.api.RetrofitInstance
import com.ghm.personalgrowth.model.CardItem
import com.ghm.personalgrowth.model.PexelsResponse
import androidx.lifecycle.ViewModelProvider
import com.ghm.personalgrowth.viewmodel.QuoteViewModel
import com.ghm.personalgrowth.viewmodel.QuoteViewModelFactory
import com.ghm.personalgrowth.viewmodel.TaskViewModel
import com.ghm.personalgrowth.viewmodel.TaskViewModelFactory
import com.ghm.personalgrowth.ui.home.CardStackView
import com.ghm.personalgrowth.ui.home.OfferCard

class MainhomeFragment : Fragment() {

    private var _binding: FragmentMainhomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var quoteViewModel: QuoteViewModel
    private lateinit var taskViewModel: TaskViewModel
    private lateinit var cardStackView: CardStackView
    private var currentCardIndex = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMainhomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize ViewModels
        val quoteFactory = QuoteViewModelFactory()
        quoteViewModel = ViewModelProvider(this, quoteFactory)[QuoteViewModel::class.java]
        
        val taskFactory = TaskViewModelFactory((requireActivity().application as com.ghm.personalgrowth.Database.MyApp).taskDatabase)
        taskViewModel = ViewModelProvider(this, taskFactory)[TaskViewModel::class.java]

        // Set up click listeners
        binding.imageView.setOnClickListener {
            (activity as MainActivity).openDrawer()
        }

        binding.homeRecyclerView.layoutManager = CustomLinearLayoutManager(requireContext())

        // Displaying the initial welcome image
        // Note: welcomeImage and imgbg were removed in the new UI design

        // Observe ViewModel data
        observeViewModel()
        
        // Load initial data
        loadInitialData()
        
        // Set up card stack
        setupCardStack()

        binding.buttonLoadQuotations.setOnClickListener {
            binding.buttonLoadQuotations.visibility = View.GONE
            binding.progressBar.visibility = View.VISIBLE
            binding.placeholderText.visibility = View.GONE

            quoteViewModel.fetchQuotations()
        }
    }

    private fun observeViewModel() {
        quoteViewModel.quotes.observe(viewLifecycleOwner) { quotes ->
            if (quotes.isNotEmpty()) {
                binding.homeRecyclerView.adapter = CardAdapter(quotes, requireContext())
                                binding.progressBar.visibility = View.GONE
                                binding.homeRecyclerView.visibility = View.VISIBLE
                            }
                        }

        quoteViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        quoteViewModel.error.observe(viewLifecycleOwner) { error ->
            if (error != null) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show()
                    resetUI()
                }
            }

        // Observe task statistics
        taskViewModel.taskStats.observe(viewLifecycleOwner) { stats ->
            stats?.let {
                binding.taskCount.text = it.completedTasks.toString()
                binding.progressText.text = "${it.completionPercentage}%"
            }
        }
    }
    
    private fun loadInitialData() {
        // Load task statistics to display in the UI
        taskViewModel.loadAllTasks()
    }
    
    private fun setupCardStack() {
        cardStackView = binding.cardStackView
        
        // Create sample offer data for PersonalGrowth
        val offers = listOf(
            OfferCard(
                title = "Personal Growth Elite",
                details = "Premium Features • Unlimited Tasks • Advanced Analytics",
                price = "Free",
                loadPrice = "Premium Features",
                tax = "Always Free",
                imageRes = com.ghm.personalgrowth.R.drawable.ic_person_smiling
            ),
            OfferCard(
                title = "Goal Master Pro",
                details = "Smart Goal Tracking • Progress Analytics • Achievement Badges",
                price = "Free",
                loadPrice = "Advanced Tracking",
                tax = "No Cost",
                imageRes = com.ghm.personalgrowth.R.drawable.target
            ),
            OfferCard(
                title = "Fitness Companion",
                details = "Workout Plans • BMI Calculator • Health Insights",
                price = "Free",
                loadPrice = "Health Tools",
                tax = "Completely Free",
                imageRes = com.ghm.personalgrowth.R.drawable.fitness
            ),
            OfferCard(
                title = "Mindfulness Plus",
                details = "Daily Quotes • Meditation Guide • Stress Relief",
                price = "Free",
                loadPrice = "Mental Wellness",
                tax = "Free Forever",
                imageRes = com.ghm.personalgrowth.R.drawable.ic_gift
            ),
            OfferCard(
                title = "Productivity Boost",
                details = "Time Management • Task Scheduling • Efficiency Tips",
                price = "Free",
                loadPrice = "Productivity Tools",
                tax = "No Charges",
                imageRes = com.ghm.personalgrowth.R.drawable.todo__1_
            ),
            OfferCard(
                title = "Success Tracker",
                details = "Achievement Monitoring • Progress Reports • Milestone Celebrations",
                price = "Free",
                loadPrice = "Success Analytics",
                tax = "Always Free",
                imageRes = com.ghm.personalgrowth.R.drawable.ic_data
            )
        )
        
        // Create and add cards to the stack
        offers.forEach { offer ->
            val cardView = createCardView(offer)
            cardStackView.addCard(cardView)
        }
        
        // Set up card callbacks
        cardStackView.onCardRemoved = {
            currentCardIndex++
            updatePageIndicators(currentCardIndex)
        }
        
        // Set up initial indicators
        updatePageIndicators(0)
    }
    
    private fun createCardView(offer: OfferCard): View {
        val inflater = LayoutInflater.from(requireContext())
        val cardView = inflater.inflate(com.ghm.personalgrowth.R.layout.item_offer_card, null)
        
        // Set card dimensions
        val layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        cardView.layoutParams = layoutParams
        
        // Bind data to views
        val title = cardView.findViewById<android.widget.TextView>(com.ghm.personalgrowth.R.id.offerTitle)
        val details = cardView.findViewById<android.widget.TextView>(com.ghm.personalgrowth.R.id.offerDetails)
        val price = cardView.findViewById<android.widget.TextView>(com.ghm.personalgrowth.R.id.offerPrice)
        val loadPrice = cardView.findViewById<android.widget.TextView>(com.ghm.personalgrowth.R.id.offerLoadPrice)
        val tax = cardView.findViewById<android.widget.TextView>(com.ghm.personalgrowth.R.id.offerTax)
        val image = cardView.findViewById<android.widget.ImageView>(com.ghm.personalgrowth.R.id.offerImage)
        val buyButton = cardView.findViewById<androidx.appcompat.widget.AppCompatButton>(com.ghm.personalgrowth.R.id.buyButton)
        
        title.text = offer.title
        details.text = offer.details
        price.text = offer.price
        loadPrice.text = offer.loadPrice
        tax.text = offer.tax
        image.setImageResource(offer.imageRes)
        
        buyButton.setOnClickListener {
            Toast.makeText(requireContext(), "Starting ${offer.title}...", Toast.LENGTH_SHORT).show()
        }
        
        return cardView
    }
    
    private fun updatePageIndicators(currentIndex: Int) {
        val indicators = listOf(
            binding.dot1,
            binding.dot2,
            binding.dot3,
            binding.dot4,
            binding.dot5,
            binding.dot6
        )
        
        indicators.forEachIndexed { index, indicator ->
            if (index == currentIndex) {
                indicator.setBackgroundResource(com.ghm.personalgrowth.R.drawable.circle_dot_active)
                indicator.layoutParams.width = resources.getDimensionPixelSize(com.ghm.personalgrowth.R.dimen.dot_size_active)
                indicator.layoutParams.height = resources.getDimensionPixelSize(com.ghm.personalgrowth.R.dimen.dot_size_active)
            } else {
                indicator.setBackgroundResource(com.ghm.personalgrowth.R.drawable.circle_dot_inactive)
                indicator.layoutParams.width = resources.getDimensionPixelSize(com.ghm.personalgrowth.R.dimen.dot_size_inactive)
                indicator.layoutParams.height = resources.getDimensionPixelSize(com.ghm.personalgrowth.R.dimen.dot_size_inactive)
            }
            indicator.requestLayout()
        }
    }

    private fun resetUI() {
        binding.progressBar.visibility = View.GONE
        binding.buttonLoadQuotations.visibility = View.VISIBLE
        // Note: welcomeImage was removed in the new UI design
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}