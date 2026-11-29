package com.terra.browser.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.terra.browser.state.TerraBrowserState
import io.liquidkit.LiquidKitColors
import io.liquidkit.LiquidKitStepper
import io.liquidkit.liquidKitAppearance
import io.liquidkit.liquidKitColors
import kotlinx.coroutines.delay

private val readingZoomPercentages = listOf(50, 75, 85, 100, 115, 125, 150, 175, 200, 250, 300)

internal fun nextPageZoom(percent: Int, increase: Boolean): Int =
    if (increase) readingZoomPercentages.firstOrNull { it > percent } ?: readingZoomPercentages.last()
    else readingZoomPercentages.lastOrNull { it < percent } ?: readingZoomPercentages.first()

internal fun TerraBrowserState.stepPageZoom(tabId: String, increase: Boolean) {
    val current = tabs.firstOrNull { it.id == tabId } ?: return
    changePageZoom(tabId, nextPageZoom(current.pageZoom, increase))
}

@Composable
internal fun WebsiteZoomSetting(state: TerraBrowserState, tint: Color, colors: LiquidKitColors) {
    val tab = state.activeTab
    if (tab.isStartPage) return
    LiquidKitStepper(
        label = "此网站页面缩放",
        value = tab.pageZoom,
        onChange = { state.stepPageZoom(tab.id, it > tab.pageZoom) },
        range = readingZoomPercentages.first()..readingZoomPercentages.last(),
        tint = tint,
        colors = colors,
    )
}

@Composable
internal fun PageZoomControl(
    percent: Int,
    onStep: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val dark = liquidKitAppearance().dark
    val ink = liquidKitColors(dark).ink
    var showValue by remember { mutableStateOf(true) }
    LaunchedEffect(percent) {
        showValue = true
        delay(650)
        showValue = false
    }
    val feedback by animateFloatAsState(if (showValue) 1f else 0f, tween(100), label = "Zoom percentage")
    Box(Modifier.fillMaxSize()) {
        Spacer(Modifier.matchParentSize().pointerInput(onDismiss) { detectTapGestures { onDismiss() } })
        Box(
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().displayCutoutPadding()
                .imePadding().padding(horizontal = 16.dp, vertical = 10.dp)
                .size(242.dp, 48.dp)
                .shadow(7.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.23f),
                    spotColor = Color.Black.copy(alpha = 0.23f))
                .clip(CircleShape).background(if (dark) Color(0xFF303033) else Color.White)
                .semantics {
                    paneTitle = "页面缩放"
                    dismiss { onDismiss(); true }
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                ZoomButton(percent, false, ink, 1f - feedback, onStep)
                Spacer(Modifier.size(0.5.dp, 20.dp).background(ink.copy(alpha = 0.12f * (1f - feedback))))
                ZoomButton(percent, true, ink, 1f - feedback, onStep)
            }
            BasicText("$percent%", Modifier.alpha(feedback).clearAndSetSemantics {},
                style = TextStyle(color = ink.copy(alpha = 0.65f), fontSize = 17.sp))
        }
    }
}

@Composable
private fun RowScope.ZoomButton(percent: Int, increase: Boolean, ink: Color, alpha: Float, onStep: (Boolean) -> Unit) {
    val next = nextPageZoom(percent, increase)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = Modifier.weight(1f).fillMaxHeight()
            .background(if (pressed) ink.copy(alpha = 0.10f) else Color.Transparent)
            .semantics {
                contentDescription = if (increase) "放大页面" else "缩小页面"
                stateDescription = "$percent%"
            }
            .clickable(enabled = next != percent, role = Role.Button, interactionSource = interaction, indication = null) {
                onStep(increase)
            },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = if (increase) "大" else "小",
            modifier = Modifier.alpha(alpha * if (next == percent) 0.33f else 1f).clearAndSetSemantics {},
            style = TextStyle(color = ink, fontSize = if (increase) 20.sp else 15.sp, fontWeight = FontWeight.SemiBold),
        )
    }
}
