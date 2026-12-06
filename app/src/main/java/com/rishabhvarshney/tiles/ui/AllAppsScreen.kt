package com.rishabhvarshney.tiles.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rishabhvarshney.tiles.launcher.AppInfo

private const val SWIPE_BACK_PX = 200f

/** Plain alphabetical text list with a search box. No icons. */
@Composable
fun AllAppsScreen(
    apps: List<AppInfo>,
    onQueryChange: (String) -> Unit,
    onLaunch: (AppInfo) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Swiping right goes back to the home screen, the opposite of the swipe that opened this list.
            .pointerInput(Unit) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onDragEnd = { if (totalDrag > SWIPE_BACK_PX) onBack() },
                    onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        SearchField(onQueryChange = onQueryChange)

        Box(modifier = Modifier.padding(top = 16.dp))

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(items = apps, key = { it.id }) { app ->
                Text(
                    text = app.label,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLaunch(app) }
                        .padding(vertical = 12.dp),
                )
            }
        }
    }
}

/** Single-line search box. Reports the current text through [onQueryChange]. */
@Composable
fun SearchField(onQueryChange: (String) -> Unit) {
    // A fresh field each time All Apps opens, so the search text is cleared on return.
    val textState = rememberTextFieldState()

    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect(onQueryChange)
    }

    BasicTextField(
        state = textState,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light),
        cursorBrush = SolidColor(Color.White),
        modifier = Modifier.fillMaxWidth(),
        decorator = { innerTextField ->
            Box {
                if (textState.text.isEmpty()) {
                    Text(text = "Search", color = Color.Gray, fontSize = 22.sp, fontWeight = FontWeight.Light)
                }
                innerTextField()
            }
        },
    )
}
