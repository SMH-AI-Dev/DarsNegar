package ir.darsnegar.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.darsnegar.ai.core.DarsNegarTheme
import ir.darsnegar.ai.core.ThemeMode
import ir.darsnegar.ai.ui.AppRoot
import ir.darsnegar.ai.ui.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as DarsNegarApp).container
        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.factory(container))
            val theme by vm.themeMode.collectAsStateWithLifecycle()
            DarsNegarTheme(mode = theme) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AppRoot(container = container, mainViewModel = vm)
                }
            }
        }
    }
}
