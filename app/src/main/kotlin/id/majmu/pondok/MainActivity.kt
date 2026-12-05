package id.majmu.pondok

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import id.majmu.pondok.ui.MajmuNavHost
import id.majmu.pondok.ui.splash.SplashScreen
import id.majmu.pondok.ui.theme.MajmuTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as MajmuApplication).container

        setContent {
            MajmuTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    var showSplash by rememberSaveable { mutableStateOf(true) }
                    Crossfade(
                        targetState = showSplash,
                        animationSpec = tween(durationMillis = 350),
                        label = "splashTransition",
                    ) { isSplash ->
                        if (isSplash) {
                            SplashScreen(onFinished = { showSplash = false })
                        } else {
                            MajmuNavHost(
                                container = container,
                                showTashih = !BuildConfig.PUBLIC_ONLY,
                                editionLabel = if (BuildConfig.PUBLIC_ONLY) {
                                    "Pondok Pesantren Assyafiiyah"
                                } else {
                                    "Assyafiiyah • Internal"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
