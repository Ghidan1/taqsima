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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModelProvider
import com.ahmed.taqsima.data.formatSuggestionText
import com.ahmed.taqsima.ui.AttendanceScreen
import com.ahmed.taqsima.ui.BottomBar
import com.ahmed.taqsima.ui.DrawingScreen
import com.ahmed.taqsima.ui.HistoryScreen
import com.ahmed.taqsima.ui.ManualTeamsScreen
import com.ahmed.taqsima.ui.MatchScreen
import com.ahmed.taqsima.ui.PaymentsScreen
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
                        color = Color(0xFF0F172A),
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f)) {
                                AnimatedContent(
                                    targetState = vm.tab to vm.screen,
                                    transitionSpec = {
                                        (fadeIn() + slideInHorizontally(initialOffsetX = { it / 3 })) togetherWith
                                            (fadeOut() + slideOutHorizontally(targetOffsetX = { -it / 3 }))
                                    },
                                    label = "tab",
                                ) { (tab, screen) ->
                                    when (tab) {
                                        Tab.ATTENDANCE -> {
                                            if (vm.editingNames) {
                                                Column {
                                                    SetupScreen(vm)
                                                }
                                            } else {
                                                AttendanceScreen(
                                                    vm = vm,
                                                    onEditNames = { vm.updateEditingNames(true) },
                                                )
                                            }
                                        }
                                        Tab.TEAMS -> if (vm.manualMode) {
                                            ManualTeamsScreen(vm)
                                        } else when (screen) {
                                            Screen.DRAWING -> DrawingScreen(vm)
                                            Screen.RESULTS -> ResultsScreen(
                                                vm = vm,
                                                onShare = ::shareSuggestion,
                                                onRedraw = { vm.redrawWithConstraints() },
                                                onBack = {
                                                    vm.backToSetup()
                                                    vm.selectTab(Tab.ATTENDANCE)
                                                },
                                            )
                                            Screen.SETUP -> AttendanceScreen(
                                                vm = vm,
                                                onEditNames = { vm.updateEditingNames(true) },
                                            )
                                        }
                                        Tab.MATCH -> MatchScreen(
                                            vm = vm,
                                            onGoSplit = { vm.selectTab(Tab.ATTENDANCE) },
                                        )
                                        Tab.PAYMENTS -> PaymentsScreen(
                                            vm = vm,
                                            onShare = { text -> shareText(text, "شارك الحساب") },
                                        )
                                        Tab.HISTORY -> HistoryScreen(vm)
                                    }
                                }
                            }
                            BottomBar(vm)
                        }
                    }
                }
            }
        }
    }

    private fun shareSuggestion(index: Int) {
        val suggestion = vm.suggestions.getOrNull(index) ?: return
        val text = formatSuggestionText(suggestion, index, vm.levelNames)
        shareText(text, "شارك التقسيمة")
    }

    private fun shareText(text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, title))
    }
}
