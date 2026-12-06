package com.rishabhvarshney.tiles.ui.timesup

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rishabhvarshney.tiles.limits.LimitStore
import com.rishabhvarshney.tiles.ui.theme.TilesTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * "Time's up" for one app. Shown over the launcher after the app has been sent home.
 *
 * Go home closes it. Extend today adds minutes to that app for today only, and opens the app
 * again. With no choice made, it closes itself after [AUTO_CLOSE_MS].
 */
class TimesUpActivity : ComponentActivity() {

    private val store by lazy { LimitStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val packageName = intent.getStringExtra(EXTRA_PACKAGE)
        if (packageName == null) {
            finish()
            return
        }

        setContent {
            TilesTheme(darkTheme = true) {
                val label = remember(packageName) { labelOf(packageName) }
                val extendMinutes by produceState(initialValue = DEFAULT_EXTEND) {
                    value = store.snapshot.first().extendMinutes
                }
                val scope = rememberCoroutineScope()

                LaunchedEffect(Unit) {
                    delay(AUTO_CLOSE_MS)
                    finish()
                }

                TimesUpScreen(
                    label = label,
                    extendMinutes = extendMinutes,
                    onGoHome = { finish() },
                    onExtend = {
                        scope.launch {
                            store.extend(packageName, extendMinutes, System.currentTimeMillis())
                            packageManager.getLaunchIntentForPackage(packageName)
                                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                ?.let { startActivity(it) }
                            finish()
                        }
                    },
                )
            }
        }
    }

    private fun labelOf(packageName: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
    } catch (e: Exception) {
        packageName
    }

    companion object {
        const val EXTRA_PACKAGE = "package"
        private const val AUTO_CLOSE_MS = 10_000L
        private const val DEFAULT_EXTEND = 10
    }
}

@Composable
private fun TimesUpScreen(
    label: String,
    extendMinutes: Int,
    onGoHome: () -> Unit,
    onExtend: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Time's up",
            fontSize = 40.sp,
            fontWeight = FontWeight.Light,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "$label has used its time for today.",
            fontSize = 18.sp,
        )
        Spacer(Modifier.height(48.dp))
        TextButton(onClick = onGoHome) {
            Text("Go home", fontSize = 22.sp, fontWeight = FontWeight.Medium)
        }
        TextButton(onClick = onExtend) {
            Text("Extend today +$extendMinutes min", fontSize = 22.sp, fontWeight = FontWeight.Medium)
        }
    }
}
