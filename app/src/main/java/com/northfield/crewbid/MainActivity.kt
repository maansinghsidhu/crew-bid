package com.northfield.crewbid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.northfield.crewbid.ui.CrewBidApp
import com.northfield.crewbid.ui.CrewBidViewModel

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: CrewBidViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as CrewBidApplication).container
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CrewBidViewModel(
                    bidRepository = appContainer.bidRepository,
                    prefsRepository = appContainer.prefsRepository,
                    entitlementRepository = appContainer.entitlementRepository,
                    aiService = appContainer.aiService,
                    syncRepository = appContainer.syncRepository,
                    pdfGenerator = appContainer.pdfGenerator,
                ) as T
        }
        viewModel = ViewModelProvider(this, factory)[CrewBidViewModel::class.java]

        val deepLinkUri = intent?.data?.toString()
        setContent {
            CrewBidApp(
                viewModel = viewModel,
                initialDeepLinkUri = deepLinkUri,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        (application as CrewBidApplication).container.entitlementRepository.refreshPurchases()
    }
}
