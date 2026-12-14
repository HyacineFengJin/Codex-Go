@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package dev.codex.go.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.codex.go.R
import dev.codex.go.i18n.*
import dev.codex.go.runtime.*
import kotlin.math.roundToInt

internal fun speedLabel(value: String) = when (value) {
    "priority" -> "Fast"
    "ultrafast" -> "Ultrafast"
    else -> tr(R.string.standard_speed)
}

@Composable
internal fun EffortSheet(state: EngineState, engine: EngineService, models: () -> Unit, close: () -> Unit) {
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
            ReasoningControl(state, engine, models)
        }
    }
}

@Composable
internal fun ReasoningControl(state: EngineState, engine: EngineService, models: (() -> Unit)? = null) {
    val model = state.pickedModel ?: return
    val editable = state.phase == EnginePhase.Ready && !state.busy && !state.browsing && !state.loadingHistory && !state.accountBusy
    val stops = model.efforts.map { it.id }.filterNot { it == "persistent" }
    val canPersist = model.efforts.any { it.id == "persistent" }
    val current = model.effort(state.selectedEffort) ?: stops.firstOrNull() ?: "persistent"
    val persistent = current == "persistent"
    val speed = model.speed(state.selectedSpeed)
    val palette = MaterialTheme.colorScheme
    val accent = if (persistent || current == "ultra") LocalBentoColors.current.onLavender else palette.primary
    val track = if (persistent) listOf(Color(0xff57308f), Color(0xffab78ec))
        else listOf(Color(0xff1379ee), if (current == "ultra") Color(0xffbb78fe) else Color(0xff47a4ff))
    var menu by remember(model.id) { mutableStateOf(false) }
    var previous by remember(model.id) { mutableStateOf<String?>(null) }
    Surface(shape = RoundedCornerShape(26.dp), color = palette.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(enabled = editable && model.speeds.isNotEmpty(), onClick = {
                        if (model.speeds == listOf("priority")) engine.selectSpeed(if (speed == "priority") "default" else "priority")
                        else menu = true
                    }, modifier = Modifier.semantics { stateDescription = speedLabel(speed) }) {
                        Icon(Icons.Outlined.Bolt, tr(R.string.speed_title), tint = if (speed == "default") palette.onSurfaceVariant else palette.primary)
                    }
                    DropdownMenu(expanded = menu && editable, onDismissRequest = { menu = false }) {
                        (listOf("default") + model.speeds).forEach { tier ->
                            DropdownMenuItem(text = { Text(speedLabel(tier)) }, trailingIcon = { if (tier == speed) Icon(Icons.Outlined.Check, null) },
                                onClick = { menu = false; engine.selectSpeed(tier) })
                        }
                    }
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(effortLabel(current), style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
                    if (models != null) TextButton(onClick = models, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text(model.name, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.Outlined.ChevronRight, null, Modifier.size(16.dp))
                    }
                }
                IconButton(enabled = editable, onClick = { engine.selectEffort(null) }) {
                    Icon(Icons.Outlined.RestartAlt, tr(R.string.model_default))
                }
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (persistent) Canvas(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(29.dp).clip(CircleShape)) {
                    drawRect(Brush.horizontalGradient(track))
                    repeat(42) {
                        drawCircle(Color.White.copy(alpha = if (it % 3 == 0) .78f else .36f),
                            (if (it % 4 == 0) 1.5f else .8f).dp.toPx(),
                            Offset(size.width * ((it * 37) % 101) / 101f, size.height * (.12f + (it * 29 % 73) / 100f)))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                if (stops.size >= 2) {
                    val chosen = if (persistent) stops.lastIndex else stops.indexOf(current).coerceAtLeast(0)
                    Box(Modifier.weight(1f)) {
                    Slider(value = chosen.toFloat(), enabled = editable, steps = stops.size - 2, valueRange = 0f..stops.lastIndex.toFloat(),
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = tr(R.string.reasoning_effort)
                            stateDescription = effortLabel(current)
                        },
                        onValueChange = { engine.selectEffort(stops[it.roundToInt().coerceIn(stops.indices)]) },
                        thumb = {
                            Box(Modifier.size(34.dp).clip(CircleShape).then(when {
                                persistent -> Modifier
                                current == "ultra" -> Modifier.border(2.dp, Color(0xfff07fb8), CircleShape).background(Color.White)
                                else -> Modifier.border(1.dp, Color(0x331378ee), CircleShape).background(Color.White)
                            }))
                        },
                        track = {
                            Canvas(Modifier.fillMaxWidth().height(28.dp)) {
                                if (persistent) return@Canvas
                                drawRoundRect(palette.outlineVariant, cornerRadius = CornerRadius(size.height / 2))
                                val fraction = chosen.toFloat() / stops.lastIndex
                                if (fraction > 0) {
                                    drawRoundRect(Brush.horizontalGradient(track), size = size.copy(width = size.width * fraction + 12.dp.toPx()), cornerRadius = CornerRadius(size.height / 2))
                                    if (current == "ultra") repeat(30) {
                                        drawCircle(Color.White.copy(alpha = .55f), (if (it % 4 == 0) 1.4f else .85f).dp.toPx(),
                                            Offset(size.width * ((it * 37) % 101) / 101f, size.height * (.12f + (it * 29 % 73) / 100f)))
                                    }
                                }
                                stops.indices.forEach { index ->
                                    drawCircle(Color.White.copy(alpha = .72f), 2.5.dp.toPx(),
                                        Offset(3.dp.toPx() + (size.width - 6.dp.toPx()) * index / stops.lastIndex, center.y))
                                }
                            }
                        })
                    // Persistent is separate from Ultra. A tap on the last stop must still exit it.
                    if (persistent && editable) Box(Modifier.matchParentSize().pointerInput(stops) {
                        detectTapGestures { point ->
                            val inset = 17.dp.toPx()
                            val fraction = ((point.x - inset) / (size.width - 2 * inset).coerceAtLeast(1f)).coerceIn(0f, 1f)
                            engine.selectEffort(stops[(fraction * stops.lastIndex).roundToInt()])
                        }
                    })
                    }
                } else stops.singleOrNull()?.let { option ->
                    TextButton(enabled = editable, onClick = { engine.selectEffort(option) }, modifier = Modifier.weight(1f)) { Text(effortLabel(option)) }
                }
                if (canPersist) IconToggleButton(checked = persistent, enabled = editable && stops.isNotEmpty(), onCheckedChange = { enabled ->
                    if (enabled) { previous = current; engine.selectEffort("persistent") }
                    else engine.selectEffort(previous?.takeIf { it in stops } ?: model.defaultEffort?.takeIf { it in stops } ?: stops.first())
                }, colors = IconButtonDefaults.iconToggleButtonColors(containerColor = palette.surfaceContainerLowest, checkedContainerColor = Color.White, checkedContentColor = Color(0xff6735b2))) {
                    Icon(Icons.Outlined.AllInclusive, tr(R.string.effort_persistent))
                }
                }
            }
            if (state.busy) Text(tr(R.string.adjust_after_the_task_ends), style = MaterialTheme.typography.bodySmall)
            if (model.speeds.isNotEmpty()) Text(if (speed == "default") speedLabel(speed) else tr(R.string.speed_usage, speedLabel(speed)),
                color = palette.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
    }
}
