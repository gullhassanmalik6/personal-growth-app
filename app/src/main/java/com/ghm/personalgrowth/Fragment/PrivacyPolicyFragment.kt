package com.ghm.personalgrowth.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebViewClient
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.config.ApiConfig
import com.ghm.personalgrowth.databinding.FragmentPrivacyPolicyBinding

class PrivacyPolicyFragment : Fragment() {

    private var _binding: FragmentPrivacyPolicyBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPrivacyPolicyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBackPrivacy.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.webPrivacy.webViewClient = WebViewClient()
        binding.webPrivacy.settings.javaScriptEnabled = false

        val hostedUrl = ApiConfig.PRIVACY_POLICY_URL
        if (hostedUrl.isNotBlank()) {
            binding.webPrivacy.loadUrl(hostedUrl)
        } else {
            binding.webPrivacy.loadUrl("file:///android_asset/privacy_policy.html")
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
