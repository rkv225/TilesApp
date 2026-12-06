package com.rishabhvarshney.tiles.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rishabhvarshney.tiles.limits.Essentials
import com.rishabhvarshney.tiles.limits.LimitsSnapshot
import com.rishabhvarshney.tiles.limits.MS_PER_MINUTE

/**
 * Chooses the daily limit for one app. Null means no limit.
 * The current choice is marked, and today's usage is shown above the list.
 */
@Composable
fun AppLimitScreen(state: LauncherUiState, vm: LauncherViewModel) {
    val packageName = state.limitTarget ?: return
    val label = state.apps.firstOrNull { it.packageName == packageName }?.label ?: packageName
    val current = state.limits.limits[packageName]
    val usedMinutes = (state.limits.usedMs[packageName] ?: 0L) / MS_PER_MINUTE
    val extraMinutes = state.limits.extraMinutes[packageName] ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = vm::showBoard) { Text("Back", fontWeight = FontWeight.Medium) }
        }

        Text(text = label, fontSize = 28.sp, fontWeight = FontWeight.Light)
        if (packageName in state.essentials) {
            Text(
                text = "$label is an essential app, so it never has a limit. " +
                    "Essentials: ${Essentials.NAMES}.",
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
            return@Column
        }
        Text(
            text = "Used today: $usedMinutes min" + if (extraMinutes > 0) " (+$extraMinutes borrowed)" else "",
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )
        Text(text = "Daily limit", fontSize = 13.sp, fontWeight = FontWeight.Medium)

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(LimitsSnapshot.LIMIT_CHOICES, key = { it ?: -1 }) { minutes ->
                LimitRow(
                    label = minutes?.let { "$it min" } ?: "No limit",
                    selected = minutes == current,
                    onClick = { vm.setLimit(packageName, minutes) },
                )
            }
        }
    }
}

@Composable
private fun LimitRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, fontSize = 22.sp, fontWeight = FontWeight.Light)
        if (selected) {
            Text(text = "Set", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}
