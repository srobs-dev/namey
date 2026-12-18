package io.github.srobs_dev.namey.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Theme
import io.github.srobs_dev.namey.ui.theme.Frame
import io.github.srobs_dev.namey.ui.theme.LocalLook
import io.github.srobs_dev.namey.ui.theme.Look
import io.github.srobs_dev.namey.ui.theme.cut
import io.github.srobs_dev.namey.ui.theme.drawShapes
import io.github.srobs_dev.namey.ui.theme.flower
import io.github.srobs_dev.namey.ui.theme.framed
import io.github.srobs_dev.namey.ui.theme.leaf
import io.github.srobs_dev.namey.ui.theme.ridges

@get:StringRes
val Theme.label: Int
    get() = when (this) {
        Theme.BLUE -> R.string.theme_blue
        Theme.NEON -> R.string.theme_neon
        Theme.BITCOIN -> R.string.theme_bitcoin
        Theme.PASTEL -> R.string.theme_pastel
        Theme.FOREST -> R.string.theme_forest
        Theme.MOUNTAINS -> R.string.theme_mountains
    }

/** The six themes in two rows of three, each in its own shape. */
@Composable
fun ThemePicker(theme: Theme, onChange: (Theme) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Theme.entries.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { ThemeChoice(it, selected = it == theme, onSelect = { onChange(it) }) }
            }
        }
    }
}

@Composable
private fun ThemeChoice(theme: Theme, selected: Boolean, onSelect: () -> Unit) {
    val look = LocalLook.current
    val underline = look.colors.switchTrack
    Column(
        modifier = Modifier
            .width(76.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .drawBehind {
                if (selected) {
                    val line = 3.dp.toPx()
                    drawRect(underline, Offset(0f, size.height - line), Size(size.width, line))
                }
            }
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Swatch(theme, selected)
        Text(
            text = stringResource(theme.label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) look.colors.text else look.colors.muted,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** A small picture of the theme, the same in every theme, with a tick on the chosen one. */
@Composable
private fun Swatch(theme: Theme, selected: Boolean) {
    val box = Modifier.size(58.dp)
    when (theme) {
        Theme.BLUE -> Box(box.background(Color(0xFF002868), RoundedCornerShape(18.dp))) {
            Mark(selected, Color(0xFF8DB2F5))
        }

        Theme.NEON -> Box(
            box.framed(cut(14.dp), Color(0xFF0C1020), Frame(Color(0xFF2BE7FF), 2.dp, 2.dp, cut(13.2.dp))),
        ) {
            Mark(selected, Color(0xFFFF4FD0))
        }

        Theme.BITCOIN -> Box(
            box.drawBehind {
                scale(size.width / 58f, size.height / 58f, pivot = Offset.Zero) {
                    listOf(17f, 29f, 41f).forEach {
                        val line = Color(0xFFC97612)
                        drawLine(line, Offset(it, 1f), Offset(it, 57f), 3.5f, StrokeCap.Round)
                        drawLine(line, Offset(1f, it), Offset(57f, it), 3.5f, StrokeCap.Round)
                    }
                }
            },
        ) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .background(Color(0xFFF7931A), RoundedCornerShape(7.dp)),
            ) {
                Mark(selected, Color(0xFF1A1206))
            }
        }

        Theme.PASTEL -> Box(
            box.drawBehind {
                val pink = Color(0xFFF3BFC1)
                flower(62f, Offset(-2f, -2f), pink)
                drawCircle(pink, 8.dp.toPx(), center)
            },
        ) {
            Mark(selected, Color(0xFF7A4355))
        }

        Theme.FOREST -> Box(box.background(Color(0xFF3C6B45), leaf(26.dp, 5.dp))) {
            Mark(selected, Color(0xFFF4D28C))
        }

        Theme.MOUNTAINS -> Box(
            box
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(0f to Color(0xFFF9D9C6), 0.62f to Color(0xFFEAEDE8)))
                .drawBehind {
                    drawShapes(ridges(58f, 58f, .46f, listOf(Color(0xFFB9D2D3), Color(0xFF7FA6AA), Color(0xFF3C6A71))))
                },
        ) {
            // The dot sits in the sky, above the dark ridges.
            Mark(selected, if (selected) Color(0xFF16282B) else Color(0xFFEC9670), Modifier.padding(bottom = 18.dp))
        }
    }
}

/** A tick on the chosen theme, a dot on the others. */
@Composable
private fun BoxScope.Mark(selected: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.align(Alignment.Center).size(if (selected) 24.dp else 16.dp)) {
        if (selected) {
            tick(color)
        } else {
            drawCircle(color)
        }
    }
}

private fun DrawScope.tick(color: Color) {
    val unit = size.width / 24f
    val path = Path().apply {
        moveTo(20f, 6f)
        lineTo(9f, 17f)
        lineTo(4f, 12f)
    }
    scale(unit, unit, pivot = Offset.Zero) {
        drawPath(path, color, style = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** A switch in the shape of the theme. The row around it does the switching. */
@Composable
fun ThemedSwitch(checked: Boolean, look: Look = LocalLook.current) {
    val (track, thumb) = look.switchShapes
    val colors = look.colors
    Box(
        modifier = Modifier
            .size(52.dp, 32.dp)
            .then(
                if (checked) {
                    Modifier.background(colors.switchTrack, track)
                } else {
                    Modifier.border(2.dp, colors.outline, track)
                },
            )
            .padding(if (checked) 4.dp else 8.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(if (checked) 24.dp else 16.dp)
                .background(if (checked) colors.switchThumb else colors.outline, thumb),
        )
    }
}
