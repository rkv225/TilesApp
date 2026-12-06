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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rishabhvarshney.tiles.data.TileKind

/** Pick info tiles and apps to add to the board. Respects the tile limit. */
@Composable
fun AddTileScreen(state: LauncherUiState, vm: LauncherViewModel, onPickPerson: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val apps = state.unpinnedApps.filter { it.label.contains(query.trim(), ignoreCase = true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = vm::showBoard) { Text("Back", fontWeight = FontWeight.Medium) }
            Text(
                text = "${state.tiles.size} of ${state.settings.tileLimit} tiles",
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 14.dp),
            )
        }

        state.message?.let { message ->
            Text(
                text = message,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = vm::dismissMessage)
                    .padding(vertical = 8.dp),
            )
        }

        SearchField(onQueryChange = { query = it })

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (state.missingInfoKinds.isNotEmpty()) {
                item { SectionTitle("Info") }
                items(state.missingInfoKinds) { kind ->
                    ListRow(label = infoLabel(kind), onClick = { vm.addInfo(kind) })
                }
            }
            item { SectionTitle("People") }
            item { ListRow(label = "Add a person...", onClick = onPickPerson) }
            val limited = state.unpinnedLimitedApps.filter { it.label.contains(query.trim(), ignoreCase = true) }
            if (limited.isNotEmpty()) {
                item { SectionTitle("Time left") }
                items(items = limited, key = { "timeleft-${it.id}" }) { app ->
                    ListRow(label = "${app.label}, time left", onClick = { vm.addTimeLeft(app) })
                }
            }
            // Unread counts can be added for any app, so this list only appears while searching.
            if (query.isNotBlank()) {
                val unread = state.unreadCandidates.filter { it.label.contains(query.trim(), ignoreCase = true) }
                if (unread.isNotEmpty()) {
                    item { SectionTitle("Unread count") }
                    items(items = unread, key = { "unread-${it.packageName}" }) { app ->
                        ListRow(label = "${app.label}, unread", onClick = { vm.addUnread(app) })
                    }
                }
            }
            if (apps.isNotEmpty()) {
                item { SectionTitle("Apps") }
                items(items = apps, key = { it.id }) { app ->
                    ListRow(label = app.label, onClick = { vm.addApp(app) })
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun ListRow(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        fontSize = 22.sp,
        fontWeight = FontWeight.Light,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    )
}

private fun infoLabel(kind: TileKind): String = when (kind) {
    TileKind.TIME -> "Time"
    TileKind.DATE -> "Date"
    TileKind.ALARM -> "Next alarm"
    TileKind.PHONE -> "Phone (missed calls)"
    TileKind.MESSAGES -> "Messages (unread)"
    TileKind.CALENDAR -> "Next event"
    TileKind.BATTERY -> "Battery"
    TileKind.TIME_LEFT -> "Time left"
    TileKind.SCREEN_TIME -> "Screen time today"
    TileKind.LOCK -> "Screen lock"
    TileKind.UNREAD -> "Unread count"
    TileKind.APP, TileKind.PERSON -> "App"
}
