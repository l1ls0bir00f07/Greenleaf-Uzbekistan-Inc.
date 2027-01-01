package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenOutlineLight
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenWhite
import java.util.Locale

private fun colorToHex(color: Color): String =
    String.format(Locale.US, "#%06X", color.toArgb() and 0xFFFFFF)

private fun colorToHsv(color: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv
}

/**
 * Interactive color field with current preview swatch, HEX badge, quick presets,
 * and a full HSV color palette dialog supporting arbitrary hues/saturation/brightness
 * plus direct HEX entry.
 */
@Composable
fun TavenColorPaletteField(
    label: String,
    selectedHex: String,
    presets: List<Pair<String, String>>,
    openPaletteLabel: String,
    applyLabel: String,
    cancelLabel: String,
    hexLabel: String,
    onSelectHex: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val resolvedColor = parseHexColorOrDefault(selectedHex, TavenIndigo)
    val displayHex = selectedHex.trim().uppercase().takeIf { it.matches(Regex("^#[0-9A-F]{6}$")) }
        ?: colorToHex(resolvedColor)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

        Surface(
            onClick = { showDialog = true },
            shape = RoundedCornerShape(14.dp),
            color = TavenSurfaceSoft,
            border = BorderStroke(1.dp, TavenOutlineLight),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(resolvedColor)
                            .border(1.5.dp, TavenOutlineLight, CircleShape)
                    )
                    Text(
                        text = displayHex,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = openPaletteLabel,
                        tint = TavenIndigo,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = openPaletteLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = TavenIndigo,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets, key = { it.first }) { (hex, _) ->
                val isSelected = displayHex.equals(hex, ignoreCase = true)
                val swatchColor = parseHexColorOrDefault(hex, TavenSurfaceSoft)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onSelectHex(hex.uppercase()) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 34.dp else 28.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) TavenIndigo else TavenOutlineLight,
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }

    if (showDialog) {
        TavenColorPaletteDialog(
            title = label,
            initialHex = displayHex,
            presets = presets,
            applyLabel = applyLabel,
            cancelLabel = cancelLabel,
            hexLabel = hexLabel,
            onDismiss = { showDialog = false },
            onConfirm = { newHex ->
                onSelectHex(newHex)
                showDialog = false
            }
        )
    }
}

@Composable
private fun TavenColorPaletteDialog(
    title: String,
    initialHex: String,
    presets: List<Pair<String, String>>,
    applyLabel: String,
    cancelLabel: String,
    hexLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val initialColor = remember(initialHex) { parseHexColorOrDefault(initialHex, TavenIndigo) }
    val initialHsv = remember(initialColor) { colorToHsv(initialColor) }

    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember { mutableStateOf(colorToHex(initialColor)) }

    val activeColor = remember(hue, sat, value) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    }

    fun syncHexFromHsv() {
        hexInput = colorToHex(Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = TavenWhite,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(activeColor)
                                .border(1.dp, TavenOutlineLight, CircleShape)
                        )
                        Text(
                            text = colorToHex(activeColor),
                            style = MaterialTheme.typography.labelLarge,
                            color = TavenMutedText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // 2D Saturation x Value gradient canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, TavenOutlineLight, RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                sat = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                value = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                syncHexFromHsv()
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                value = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                syncHexFromHsv()
                            }
                        }
                ) {
                    val pureHue = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.White, pureHue)
                            )
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black)
                            )
                        )
                        val cx = sat * size.width
                        val cy = (1f - value) * size.height
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.55f),
                            radius = 12.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 10.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                }

                // Rainbow Hue slider bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, TavenOutlineLight, RoundedCornerShape(999.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                hue = ((offset.x / size.width.toFloat()) * 360f).coerceIn(0f, 359.9f)
                                syncHexFromHsv()
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width.toFloat()) * 360f).coerceIn(0f, 359.9f)
                                syncHexFromHsv()
                            }
                        }
                ) {
                    val rainbowColors = remember {
                        listOf(
                            Color(0xFFFF0000),
                            Color(0xFFFFFF00),
                            Color(0xFF00FF00),
                            Color(0xFF00FFFF),
                            Color(0xFF0000FF),
                            Color(0xFFFF00FF),
                            Color(0xFFFF0000)
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(brush = Brush.horizontalGradient(rainbowColors))
                        val hx = ((hue / 360f) * size.width).coerceIn(10.dp.toPx(), size.width - 10.dp.toPx())
                        drawCircle(
                            color = Color.White,
                            radius = 11.dp.toPx(),
                            center = Offset(hx, size.height / 2f),
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.45f),
                            radius = 12.5.dp.toPx(),
                            center = Offset(hx, size.height / 2f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }

                // Quick preset swatches inside palette dialog
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(presets, key = { "dlg_${it.first}" }) { (hex, _) ->
                        val c = parseHexColorOrDefault(hex, TavenSurfaceSoft)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    val hsv = colorToHsv(c)
                                    hue = hsv[0]
                                    sat = hsv[1]
                                    value = hsv[2]
                                    hexInput = hex.uppercase()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(1.dp, TavenOutlineLight, CircleShape)
                            )
                        }
                    }
                }

                // Exact HEX input
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val filtered = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                        hexInput = filtered
                        if (filtered.matches(Regex("^#[0-9A-F]{6}$"))) {
                            val parsed = parseHexColorOrDefault(filtered, activeColor)
                            val hsv = colorToHsv(parsed)
                            hue = hsv[0]
                            sat = hsv[1]
                            value = hsv[2]
                        }
                    },
                    label = { Text(hexLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(cancelLabel)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(colorToHex(activeColor)) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TavenIndigo, contentColor = TavenWhite),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(applyLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
