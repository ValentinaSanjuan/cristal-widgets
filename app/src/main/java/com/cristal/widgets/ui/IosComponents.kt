package com.cristal.widgets.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Título grande al estilo iOS. */
@Composable
fun LargeTitle(title: String, subtitle: String? = null) {
    val ios = LocalIos.current
    Column(Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp)) {
        Text(title, style = IosType.largeTitle, color = ios.label)
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = IosType.subhead, color = ios.secondary)
        }
    }
}

/** Barra superior con botón "‹ Atrás" y título centrado. */
@Composable
fun TopBar(title: String, back: String, onBack: () -> Unit) {
    val ios = LocalIos.current
    Box(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(48.dp),
    ) {
        Row(
            Modifier
                .align(Alignment.CenterStart)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onBack)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("‹", style = IosType.title2.copy(fontWeight = FontWeight.Normal), color = ios.accent)
            Spacer(Modifier.width(4.dp))
            Text(back, style = IosType.body, color = ios.accent)
        }
        Text(title, style = IosType.headline, color = ios.label, modifier = Modifier.align(Alignment.Center))
    }
}

/** Grupo de filas con esquinas redondeadas (lista "inset grouped" de iOS). */
@Composable
fun Group(
    header: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ios = LocalIos.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        if (header != null) {
            Text(
                header.uppercase(),
                style = IosType.footnote,
                color = ios.secondary,
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp, top = 22.dp),
            )
        } else {
            Spacer(Modifier.height(22.dp))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ios.group)
                .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            content = content,
        )
        if (footer != null) {
            Text(
                footer,
                style = IosType.footnote,
                color = ios.secondary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp),
            )
        }
    }
}

@Composable
fun Separator(inset: Dp = 16.dp) {
    val ios = LocalIos.current
    Box(Modifier.fillMaxWidth().padding(start = inset).height(0.5.dp).background(ios.separator))
}

/** Fila básica: título a la izquierda y lo que quieras a la derecha. */
@Composable
fun Cell(
    title: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    titleColor: Color? = null,
    trailing: @Composable () -> Unit = {},
) {
    val ios = LocalIos.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = IosType.body, color = titleColor ?: ios.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = IosType.footnote, color = ios.secondary)
        }
        trailing()
    }
}

@Composable
fun NavCell(title: String, value: String? = null, subtitle: String? = null, leading: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    val ios = LocalIos.current
    Cell(title, subtitle, leading, onClick) {
        if (value != null) {
            Text(value, style = IosType.body, color = ios.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp).widthIn(max = 170.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text("›", style = IosType.title2.copy(fontWeight = FontWeight.Normal), color = ios.tertiary)
    }
}

/** Icono cuadrado de color (como en Ajustes de iOS). */
@Composable
fun SettingsIcon(symbol: String, color: Color) {
    Box(
        Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)).background(color),
        contentAlignment = Alignment.Center,
    ) { Text(symbol, style = IosType.callout, color = Color.White) }
}

@Composable
fun ToggleCell(title: String, checked: Boolean, subtitle: String? = null, onChange: (Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Cell(title, subtitle, onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onChange(!checked)
    }) {
        IosSwitch(checked) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onChange(it)
        }
    }
}

/** Interruptor verde de iOS. */
@Composable
fun IosSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val ios = LocalIos.current
    val track by animateColorAsState(if (checked) ios.green else ios.fill, label = "track")
    val offset by animateDpAsState(if (checked) 20.dp else 0.dp, spring(dampingRatio = 0.7f, stiffness = 600f), label = "thumb")
    Box(
        Modifier
            .size(51.dp, 31.dp)
            .clip(CircleShape)
            .background(track)
            .clickable(remember { MutableInteractionSource() }, indication = null) { onChange(!checked) }
            .padding(2.dp),
    ) {
        Box(
            Modifier
                .offset(x = offset)
                .size(27.dp)
                .shadow(3.dp, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

/** Control segmentado de iOS. */
@Composable
fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val ios = LocalIos.current
    val haptics = LocalHapticFeedback.current
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(ios.fill)
            .padding(2.dp),
    ) {
        val n = options.size.coerceAtLeast(1)
        val segW = maxWidth / n
        val x by animateDpAsState(segW * selected.coerceIn(0, n - 1), spring(dampingRatio = 0.8f, stiffness = 500f), label = "seg")
        if (selected in options.indices) {
            Box(
                Modifier
                    .offset(x = x)
                    .width(segW)
                    .fillMaxHeight()
                    .shadow(2.dp, RoundedCornerShape(7.dp))
                    .background(ios.segment, RoundedCornerShape(7.dp)),
            )
        }
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { i, label ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            if (i != selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(i)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = IosType.footnote.copy(fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Medium),
                        color = if (i == selected) Color(0xFF111114) else ios.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun SegmentedCell(options: List<String>, selected: Int, title: String? = null, onSelect: (Int) -> Unit) {
    val ios = LocalIos.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        if (title != null) {
            Text(title, style = IosType.body, color = ios.label)
            Spacer(Modifier.height(8.dp))
        }
        Segmented(options, selected, onSelect = onSelect)
    }
}

@Composable
fun SliderCell(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    steps: Int = 0,
    onChange: (Float) -> Unit,
) {
    val ios = LocalIos.current
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = IosType.body, color = ios.label, modifier = Modifier.weight(1f))
            Text(valueText, style = IosType.body, color = ios.secondary)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = ios.accent,
                inactiveTrackColor = ios.fill,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
    }
}

/** Fila de círculos de color. */
@Composable
fun SwatchRow(colors: List<Int>, selected: Int?, onSelect: (Int) -> Unit) {
    val ios = LocalIos.current
    val haptics = LocalHapticFeedback.current
    LazyRow(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
    ) {
        itemsIndexed(colors) { _, c ->
            val isSel = selected != null && (c or 0xFF000000.toInt()) == (selected or 0xFF000000.toInt())
            Box(
                Modifier
                    .size(34.dp)
                    .then(if (isSel) Modifier.border(2.5.dp, ios.accent, CircleShape).padding(4.dp) else Modifier)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(0.5.dp, ios.separator, CircleShape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(c)
                    },
            )
        }
    }
}

/** Barra de colores para elegir un tono libre. */
@Composable
fun HueCell(hue: Float, onChange: (Float) -> Unit) {
    val ios = LocalIos.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("Color personalizado", style = IosType.body, color = ios.label)
        Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            (0..6).map { Color.hsv(it * 60f % 360f, 0.55f, 1f) }
                        )
                    ),
            )
            Slider(
                value = hue,
                onValueChange = onChange,
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.hsv(hue, 0.55f, 1f),
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                ),
            )
        }
    }
}

/** Botón ancho y redondeado. */
@Composable
fun PillButton(text: String, modifier: Modifier = Modifier, filled: Boolean = true, onClick: () -> Unit) {
    val ios = LocalIos.current
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(if (filled) Color.White else ios.fill)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = IosType.headline, color = if (filled) Color(0xFF111114) else ios.label)
    }
}

/** Campo de texto sin bordes, como los de iOS. */
@Composable
fun TextCell(
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    imeAction: ImeAction = ImeAction.Done,
    leading: (@Composable () -> Unit)? = null,
    onDone: () -> Unit = {},
) {
    val ios = LocalIos.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 46.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        }
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, style = IosType.body, color = ios.tertiary)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = IosType.body.copy(color = ios.label),
                cursorBrush = SolidColor(ios.accent),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                keyboardActions = KeyboardActions(onDone = { onDone() }, onSearch = { onDone() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Toque con rebote: el elemento se encoge un poco al presionarlo, como en iOS. */
fun Modifier.bouncyClick(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = 0.6f, stiffness = 700f),
        label = "rebote",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interaction, indication = null, onClick = onClick)
}

/** Opciones como píldoras que saltan de línea si no caben (para listas largas). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillChoices(title: String?, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val ios = LocalIos.current
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (title != null) {
            Text(title, style = IosType.body, color = ios.label)
            Spacer(Modifier.height(10.dp))
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEachIndexed { i, label ->
                val isSel = i == selected
                val bg by animateColorAsState(if (isSel) Color.White else ios.fill, label = "pill")
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(bg)
                        .bouncyClick {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(i)
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                ) {
                    Text(
                        label,
                        style = IosType.subhead.copy(fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium),
                        color = if (isSel) Color(0xFF111114) else ios.label,
                    )
                }
            }
        }
    }
}
