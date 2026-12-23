package com.crossthreads.bible

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.crossthreads.bible.di.ProvideAppContainer
import com.crossthreads.bible.ui.navigation.DeepLinkParser
import com.crossthreads.bible.ui.navigation.MainScreen
import com.crossthreads.bible.ui.navigation.MainViewModel

class MainActivity : ComponentActivity() {

    private lateinit var mainViewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mainViewModel = ViewModelProvider(
            this,
            MainViewModel.Factory(application)
        )[MainViewModel::class.java]

        val initialDeepLink = if (savedInstanceState == null) {
            DeepLinkParser.parseIntent(intent)?.also { mainViewModel.applyDeepLink(it) }
        } else {
            null
        }

        setContent {
            ProvideAppContainer(mainViewModel.container) {
                MainScreen(
                    viewModel = mainViewModel,
                    startOnReader = initialDeepLink != null && !initialDeepLink.openDailyScriptorium
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DeepLinkParser.parseIntent(intent)?.let { deepLink ->
            mainViewModel.applyDeepLink(deepLink)
        }
    }
}
