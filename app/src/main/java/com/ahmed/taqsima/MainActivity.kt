package com.ahmed.taqsima

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModelProvider
import com.ahmed.taqsima.data.formatSuggestionText
import com.ahmed.taqsima.ui.DrawingScreen
import com.ahmed.taqsima.ui.ResultsScreen
import com.ahmed.taqsima.ui.SetupScreen
import com.ahmed.taqsima.ui.TaqsimaTheme

class MainActivity : ComponentActivity() {
    private lateinit var vm: TaqsimaViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vm = ViewModelProvider(this)[TaqsimaViewModel::class.java]
        setContent {
            TaqsimaTheme {
                // Force RTL for the Arabic UI regardless of system language.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Color(0xFF0F1420),
                    ) {
                        AnimatedContent(
                            targetState = vm.screen,
                            transitionSpec = {
                                (fadeIn() + slideInHorizontally(initialOffsetX = { it / 3 })) togetherWith
                                    (fadeOut() + slideOutHorizontally(targetOffsetX = { -it / 3 }))
                            },
                            label = "screen",
                        ) { screen ->
                            when (screen) {
                                Screen.SETUP -> SetupScreen(vm)
                                Screen.DRAWING -> DrawingScreen(vm)
                                Screen.RESULTS -> ResultsScreen(
                                    vm = vm,
                                    onShare = ::shareSuggestion,
                                    onRedraw = { vm.startDraw() },
                                    onBack = { vm.backToSetup() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun shareSuggestion(index: Int) {
        val suggestion = vm.suggestions.getOrNull(index) ?: return
        val text = formatSuggestionText(suggestion, index, vm.levelNames)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "شارك التقسيمة"))
    }
}
