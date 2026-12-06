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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rishabhvarshney.tiles.data.IconStyle
import com.rishabhvarshney.tiles.data.Settings
import com.rishabhvarshney.tiles.launcher.HomeRole
import com.rishabhvarshney.tiles.limits.LimitsSnapshot

@Composable
fun SettingsScreen(state: LauncherUiState, vm: LauncherViewModel) {
    val settings = state.settings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(onClick = vm::showBoard) { Text("Back", fontWeight = FontWeight.Medium) }

        Text(
            text = "Settings",
            fontSize = 32.sp,
            fontWeight = FontWeight.Light,
            modifier = Modifier.padding(bottom = 16.dp),
        )

        SwitchRow(label = "Dark theme", checked = settings.darkTheme, onChange = vm::setDarkTheme)
        SwitchRow(label = "Grayscale tiles", checked = settings.grayscale, onChange = vm::setGrayscale)

        ChoiceRow(label = "Tile size", choices = TILE_SIZES, selected = settings.columns, onChange = vm::setColumns)
        Text(
            text = "Bigger tiles fit fewer on a row. With few tiles, the rows stretch to fill the screen.",
            fontSize = 13.sp,
        )

        ChoiceRow(label = "Tile text", choices = TILE_TEXTS, selected = settings.textPercent, onChange = vm::setTextPercent)
        Text(
            text = "The size of the text and icons inside tiles. Use Big or Bigger with large tiles.",
            fontSize = 13.sp,
        )

        ChoiceRow(
            label = "App icons",
            choices = ICON_STYLES,
            selected = settings.iconStyle,
            onChange = vm::setIconStyle,
        )
        Text(
            text = "Mono shows a white single-colour icon. Colour shows each app's own icon.",
            fontSize = 13.sp,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Tile limit", fontSize = 18.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { vm.setTileLimit(settings.tileLimit - 1) },
                    enabled = settings.tileLimit > Settings.MIN_TILE_LIMIT,
                ) { Text("-", fontSize = 20.sp) }
                Text(text = settings.tileLimit.toString(), fontSize = 18.sp)
                TextButton(
                    onClick = { vm.setTileLimit(settings.tileLimit + 1) },
                    enabled = settings.tileLimit < Settings.MAX_TILE_LIMIT,
                ) { Text("+", fontSize = 20.sp) }
            }
        }
        Text(
            text = "The most tiles the home screen will hold. Removing tiles does not change this.",
            fontSize = 13.sp,
        )

        ExtendRow(
            minutes = state.limits.extendMinutes,
            onChange = vm::setExtendMinutes,
        )
        Text(
            text = "When an app runs out of time, Extend today adds this many minutes to that app for today only.",
            fontSize = 13.sp,
        )

        val context = LocalContext.current
        LinkRow(
            label = "Setup and permissions",
            value = if (state.setupLeft == 0) "All set" else "${state.setupLeft} to do",
            onClick = vm::openSetup,
        )
        LinkRow(
            label = "Switch home app",
            value = "Open",
            onClick = { context.startActivity(HomeRole.homeSettingsIntent()) },
        )
        Text(
            text = "Pick your old launcher there to stop using Tiles. Settings itself is never limited.",
            fontSize = 13.sp,
        )
    }
}

/** Tile size as grid columns: the fewer columns, the bigger the tiles. */
private val TILE_SIZES = listOf("Small" to 4, "Medium" to 3, "Large" to 2)

/** Text and icon size inside tiles, in percent. */
private val TILE_TEXTS = listOf("Normal" to 100, "Big" to 130, "Bigger" to 160)

/** Whether app icons on tiles are white glyphs or the apps' own icons. */
private val ICON_STYLES = listOf("Mono" to IconStyle.MONO, "Colour" to IconStyle.COLOUR)

/** A label with a few named values to pick from. The current one is bold. */
@Composable
private fun <T> ChoiceRow(label: String, choices: List<Pair<String, T>>, selected: T, onChange: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, fontSize = 18.sp)
        Row {
            choices.forEach { (name, value) ->
                TextButton(onClick = { onChange(value) }) {
                    Text(
                        text = name,
                        fontSize = 16.sp,
                        fontWeight = if (value == selected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

/** Steps the extend amount through [LimitsSnapshot.EXTEND_CHOICES]. */
@Composable
private fun ExtendRow(minutes: Int, onChange: (Int) -> Unit) {
    val choices = LimitsSnapshot.EXTEND_CHOICES
    val index = choices.indexOf(minutes).coerceAtLeast(0)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "Extend today by", fontSize = 18.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { onChange(choices[index - 1]) },
                enabled = index > 0,
            ) { Text("-", fontSize = 20.sp) }
            Text(text = "$minutes min", fontSize = 18.sp)
            TextButton(
                onClick = { onChange(choices[index + 1]) },
                enabled = index < choices.lastIndex,
            ) { Text("+", fontSize = 20.sp) }
        }
    }
}

/** A row that opens another screen, with a short status on the right. */
@Composable
private fun LinkRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, fontSize = 18.sp)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, fontSize = 18.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
