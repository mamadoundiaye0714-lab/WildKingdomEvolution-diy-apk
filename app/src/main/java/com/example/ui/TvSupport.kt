package com.example.ui

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.DeepCanopy
import com.example.ui.theme.OasisTeal
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.SavannaGold

fun isAndroidTvDevice(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    val isTvMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    return isTvMode || hasLeanback
}

fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(16.dp),
    glowColor: Color = SavannaGold,
    focusScale: Float = 1.04f,
    onFocused: (() -> Unit)? = null,
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) focusScale else 1f, label = "tvFocusScale")
    this
        .scale(scale)
        .onFocusChanged { state ->
            val nowFocused = state.isFocused || state.hasFocus
            if (nowFocused && !focused) {
                onFocused?.invoke()
            }
            focused = nowFocused
        }
        .then(
            if (focused) {
                Modifier.border(2.5.dp, glowColor, shape)
            } else {
                Modifier
            }
        )
}

class DpadMotionTracker(
    private val onVectorChanged: (Float, Float) -> Unit,
) {
    private var up = false
    private var down = false
    private var left = false
    private var right = false

    fun handleKey(event: KeyEvent): Boolean {
        val pressed = event.type == KeyEventType.KeyDown
        val released = event.type == KeyEventType.KeyUp
        if (!pressed && !released) return false

        val handled = when (event.key) {
            Key.DirectionUp, Key.W -> {
                up = pressed
                true
            }
            Key.DirectionDown, Key.S -> {
                down = pressed
                true
            }
            Key.DirectionLeft, Key.A -> {
                left = pressed
                true
            }
            Key.DirectionRight, Key.D -> {
                right = pressed
                true
            }
            else -> false
        }
        if (handled) {
            val dx = (if (right) 1f else 0f) - (if (left) 1f else 0f)
            val dy = (if (down) 1f else 0f) - (if (up) 1f else 0f)
            onVectorChanged(dx, dy)
        }
        return handled
    }
}

@Composable
fun TvModeTogglePill(
    isTvView: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onToggle,
        color = if (isTvView) SavannaGold else DeepCanopy.copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isTvView) SavannaGold else OasisTeal.copy(alpha = 0.65f)),
        modifier = modifier.tvFocusHighlight(RoundedCornerShape(12.dp)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Tv,
                contentDescription = if (isTvView) "Exit TV View" else "Switch to TV View",
                tint = if (isTvView) ObsidianForest else OasisTeal,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isTvView) "TV ON" else "TV View",
                style = MaterialTheme.typography.labelLarge,
                color = if (isTvView) ObsidianForest else Color.White,
            )
        }
    }
}

@Composable
fun TvRemoteDpadHud(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        DpadHoldButton(
            icon = Icons.Default.KeyboardArrowUp,
            contentDescription = "Move Up",
            onHold = { active -> onMove(0f, if (active) -1f else 0f) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            DpadHoldButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Move Left",
                onHold = { active -> onMove(if (active) -1f else 0f, 0f) },
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(ObsidianForest.copy(alpha = 0.85f))
                    .border(1.5.dp, SavannaGold.copy(alpha = 0.7f), CircleShape),
            ) {
                Text("TV", style = MaterialTheme.typography.labelSmall, color = SavannaGold)
            }
            DpadHoldButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Move Right",
                onHold = { active -> onMove(if (active) 1f else 0f, 0f) },
            )
        }
        DpadHoldButton(
            icon = Icons.Default.KeyboardArrowDown,
            contentDescription = "Move Down",
            onHold = { active -> onMove(0f, if (active) 1f else 0f) },
        )
    }
}

@Composable
private fun DpadHoldButton(
    icon: ImageVector,
    contentDescription: String,
    onHold: (Boolean) -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianForest.copy(alpha = 0.86f))
            .border(1.dp, SavannaGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onHold(true)
                        tryAwaitRelease()
                        onHold(false)
                    },
                )
            },
    ) {
        Icon(icon, contentDescription = contentDescription, tint = AmberGlow, modifier = Modifier.size(26.dp))
    }
}

@Composable
fun TvControllerHintBar(
    hints: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ObsidianForest.copy(alpha = 0.84f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, SavannaGold.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            hints.forEach { (keyLabel, actionLabel) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Surface(
                        color = SavannaGold.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, SavannaGold.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = keyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SavannaGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(actionLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
    }
}
