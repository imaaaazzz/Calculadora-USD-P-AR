package app.currencyconvert.pen2ars

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import app.currencyconvert.pen2ars.ui.CurrencyConvertTheme
import app.currencyconvert.pen2ars.ui.MainScreen
import app.currencyconvert.pen2ars.ui.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // Mientras la app está visible: actualiza al abrir y cada 60 s. En segundo plano no consume nada.
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { vm.pollLoop() } }
        setContent { CurrencyConvertTheme { MainScreen(vm) } }
    }
}
