package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.carrom.CarromSettings
import com.example.carrom.DragStyle
import com.example.carrom.SurfaceSpeed
import com.example.ui.theme.BirchLight
import com.example.ui.theme.BirchMid
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CoinQueenTop
import com.example.ui.theme.CoinWhiteTop
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.FrameMid
import com.example.ui.theme.LaserAmber
import com.example.ui.theme.LaserEmerald
import com.example.ui.theme.LaserSky
import com.example.ui.theme.PocketWell
import com.example.ui.theme.WalnutCard
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutOutlineSubtle

private enum class DiagramKind {
    BANK_MIRROR,
    GHOST_CUT,
    BACK_REBOUND,
    QUEEN_COVER,
}

private data class TechniqueTip(
    val id: String,
    val title: String,
    val summary: String,
    val details: String,
    val diagram: DiagramKind,
)

private val techniqueTips = listOf(
    TechniqueTip(
        id = "mirror_bank",
        title = "The Mirror Bank Rule",
        summary = "Equal angle in equals equal angle out on clean cushions.",
        details = "Imagine a ghost pocket mirrored across the rail wall. Aim straight from your striker to the intersection point on the cushion — that point guarantees the rebound drops near the corner. Use 70–85% power so spin doesn't shorten the rebound.",
        diagram = DiagramKind.BANK_MIRROR,
    ),
    TechniqueTip(
        id = "ghost_cut",
        title = "Ghost-Ball Cut Geometry",
        summary = "Visualize where your striker center sits at impact.",
        details = "Draw an imaginary line from the pocket center straight through the target coin center and continue one coin-plus-striker radius behind it. Place your striker's center on that exact ghost spot for repeatable thin cuts.",
        diagram = DiagramKind.GHOST_CUT,
    ),
    TechniqueTip(
        id = "back_rebound",
        title = "Far-Wall Back Rebound",
        summary = "Score coins tucked behind your own baseline.",
        details = "When an opponent parks a coin behind your baseline, rebound off the opposite top cushion at a steep angle. On Fast/Club powder surfaces, keep your shot straight with zero side flick for predictable geometry.",
        diagram = DiagramKind.BACK_REBOUND,
    ),
    TechniqueTip(
        id = "queen_cover",
        title = "Queen & Cover Control",
        summary = "Always plan the deflection line before dropping the Queen.",
        details = "Turn on the cyan Striker Deflection Line in settings. Before potting the crimson Queen, check where a follow-up White coin sits so you can secure your +3 cover bonus cleanly on the next stroke.",
        diagram = DiagramKind.QUEEN_COVER,
    ),
)

@Composable
fun TipsScreen(
    settings: CarromSettings,
    onUpdateSettings: ((CarromSettings) -> CarromSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expandedId by remember { mutableStateOf(techniqueTips.first().id) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF211610), EspressoBg))
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.tips_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            item {
                SettingsCard(settings = settings, onUpdateSettings = onUpdateSettings)
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.techniques_section_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = BrassGold,
                )
            }

            items(techniqueTips, key = { it.id }) { tip ->
                TechniqueTipCard(
                    tip = tip,
                    expanded = expandedId == tip.id,
                    onToggle = { expandedId = if (expandedId == tip.id) "" else tip.id },
                )
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = WalnutCard.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, WalnutOutlineSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.note_practice_only),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    settings: CarromSettings,
    onUpdateSettings: ((CarromSettings) -> CarromSettings) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = WalnutCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, WalnutOutline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_section_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Trajectory bounce depth selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.setting_guide_depth),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SegmentedOptionRow(
                    options = listOf(0 to "Off", 1 to "1x", 2 to "2x", 3 to "3x"),
                    selectedValue = settings.guideDepth,
                    tagPrefix = "pref_guide",
                    onSelect = { depth -> onUpdateSettings { it.copy(guideDepth = depth) } },
                )
            }

            // Surface friction speed selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.setting_board_speed),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SegmentedOptionRow(
                    options = SurfaceSpeed.entries.map { it to it.label },
                    selectedValue = settings.surfaceSpeed,
                    tagPrefix = "pref_speed",
                    onSelect = { speed -> onUpdateSettings { it.copy(surfaceSpeed = speed) } },
                )
            }

            // Drag aiming style selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.setting_drag_style),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SegmentedOptionRow(
                    options = DragStyle.entries.map { it to it.label },
                    selectedValue = settings.dragStyle,
                    tagPrefix = "pref_drag",
                    onSelect = { style -> onUpdateSettings { it.copy(dragStyle = style) } },
                )
            }

            HorizontalDivider(color = WalnutOutlineSubtle)

            SettingsSwitchRow(
                title = stringResource(R.string.setting_deflection),
                checked = settings.showDeflection,
                tag = "switch_deflection",
                onCheckedChange = { checked -> onUpdateSettings { it.copy(showDeflection = checked) } },
            )
            SettingsSwitchRow(
                title = stringResource(R.string.setting_ghost_ball),
                checked = settings.showGhostBall,
                tag = "switch_ghost_ball",
                onCheckedChange = { checked -> onUpdateSettings { it.copy(showGhostBall = checked) } },
            )
            SettingsSwitchRow(
                title = stringResource(R.string.setting_pocket_lock),
                checked = settings.showPocketLock,
                tag = "switch_pocket_lock",
                onCheckedChange = { checked -> onUpdateSettings { it.copy(showPocketLock = checked) } },
            )
            SettingsSwitchRow(
                title = stringResource(R.string.setting_haptics),
                checked = settings.hapticsEnabled,
                tag = "switch_haptics",
                onCheckedChange = { checked -> onUpdateSettings { it.copy(hapticsEnabled = checked) } },
            )
            SettingsSwitchRow(
                title = stringResource(R.string.setting_sound),
                checked = settings.soundEnabled,
                tag = "switch_sound",
                onCheckedChange = { checked -> onUpdateSettings { it.copy(soundEnabled = checked) } },
            )
        }
    }
}

@Composable
private fun <T> SegmentedOptionRow(
    options: List<Pair<T, String>>,
    selectedValue: T,
    tagPrefix: String,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { (value, label) ->
            val selected = value == selectedValue
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color(0xFF1A120D),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (selected) BrassGold else WalnutOutline),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_${label.lowercase().replace(" ", "_")}")
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(value) },
            ) {
                Box(
                    modifier = Modifier.height(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) BrassGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF071F18),
                checkedTrackColor = LaserEmerald,
                uncheckedTrackColor = Color(0xFF1A120D),
            ),
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun TechniqueTipCard(
    tip: TechniqueTip,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tip_card_${tip.id}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggle),
        color = WalnutCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (expanded) BrassGold.copy(alpha = 0.65f) else WalnutOutline),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tip.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = tip.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = BrassGold,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GeometryDiagramBox(
                        kind = tip.diagram,
                        modifier = Modifier.size(94.dp),
                    )
                    Text(
                        text = tip.details,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun GeometryDiagramBox(kind: DiagramKind, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val pad = w * 0.08f
        val inner = w - pad * 2f

        drawRoundRect(FrameMid, size = Size(w, w), cornerRadius = CornerRadius(w * 0.14f, w * 0.14f))
        drawRoundRect(
            brush = Brush.radialGradient(listOf(BirchLight, BirchMid)),
            topLeft = Offset(pad, pad),
            size = Size(inner, inner),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        )
        fun pt(x: Float, y: Float) = Offset(pad + x * inner, pad + y * inner)
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)

        // Corner pockets
        drawCircle(PocketWell, w * 0.06f, pt(0.06f, 0.06f))
        drawCircle(PocketWell, w * 0.06f, pt(0.94f, 0.06f))
        drawCircle(PocketWell, w * 0.06f, pt(0.06f, 0.94f))
        drawCircle(PocketWell, w * 0.06f, pt(0.94f, 0.94f))

        when (kind) {
            DiagramKind.BANK_MIRROR -> {
                val start = pt(0.32f, 0.84f)
                val wall = pt(0.95f, 0.44f)
                val coin = pt(0.28f, 0.16f)
                drawLine(LaserAmber, start, wall, strokeWidth = 3f, pathEffect = dash, cap = StrokeCap.Round)
                drawLine(LaserEmerald, wall, coin, strokeWidth = 3f, pathEffect = dash, cap = StrokeCap.Round)
                drawCircle(LaserAmber, 4f, wall)
                drawCircle(CoinWhiteTop, 6f, coin)
                drawCircle(Color(0xFF1F4E5F), 7f, start)
            }
            DiagramKind.GHOST_CUT -> {
                val start = pt(0.68f, 0.84f)
                val ghost = pt(0.42f, 0.40f)
                val coin = pt(0.31f, 0.30f)
                val pocket = pt(0.07f, 0.07f)
                drawLine(LaserAmber, start, ghost, strokeWidth = 3f, pathEffect = dash, cap = StrokeCap.Round)
                drawLine(LaserEmerald, coin, pocket, strokeWidth = 3f, cap = StrokeCap.Round)
                drawCircle(LaserAmber, 7f, ghost, style = Stroke(width = 2.4f))
                drawCircle(CoinWhiteTop, 6.5f, coin)
                drawCircle(Color(0xFF1F4E5F), 7f, start)
            }
            DiagramKind.BACK_REBOUND -> {
                val start = pt(0.75f, 0.84f)
                val wall = pt(0.44f, 0.05f)
                val target = pt(0.12f, 0.84f)
                drawLine(LaserAmber, start, wall, strokeWidth = 3f, pathEffect = dash, cap = StrokeCap.Round)
                drawLine(LaserEmerald, wall, target, strokeWidth = 3f, pathEffect = dash, cap = StrokeCap.Round)
                drawCircle(LaserAmber, 4f, wall)
                drawCircle(CoinWhiteTop, 6f, pt(0.20f, 0.65f))
                drawCircle(Color(0xFF1F4E5F), 7f, start)
            }
            DiagramKind.QUEEN_COVER -> {
                val start = pt(0.50f, 0.84f)
                val ghost = pt(0.50f, 0.50f)
                val queen = pt(0.40f, 0.40f)
                val cover = pt(0.76f, 0.28f)
                drawLine(LaserAmber, start, ghost, strokeWidth = 3f, pathEffect = dash, cap = StrokeCap.Round)
                drawLine(LaserEmerald, queen, pt(0.08f, 0.08f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(LaserSky, ghost, pt(0.68f, 0.34f), strokeWidth = 2.6f, pathEffect = dash, cap = StrokeCap.Round)
                drawCircle(CoinQueenTop, 6.5f, queen)
                drawCircle(CoinWhiteTop, 6f, cover)
                drawCircle(Color(0xFF1F4E5F), 7f, start)
            }
        }
    }
}
