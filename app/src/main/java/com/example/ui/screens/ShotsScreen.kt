package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.carrom.BoardGeometry
import com.example.carrom.CarromDrills
import com.example.carrom.CarromUiState
import com.example.carrom.DrillCategory
import com.example.carrom.DrillDifficulty
import com.example.carrom.DrillPreset
import com.example.carrom.PieceType
import com.example.ui.theme.BirchLight
import com.example.ui.theme.BirchMid
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CoinBlackMid
import com.example.ui.theme.CoinQueenTop
import com.example.ui.theme.CoinWhiteTop
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.FoulCoral
import com.example.ui.theme.FrameMid
import com.example.ui.theme.LaserAmber
import com.example.ui.theme.LaserEmerald
import com.example.ui.theme.PocketWell
import com.example.ui.theme.StrikerRing
import com.example.ui.theme.WalnutCard
import com.example.ui.theme.WalnutOutline

@Composable
fun ShotsScreen(
    uiState: CarromUiState,
    onCategorySelect: (DrillCategory) -> Unit,
    onSelectDrill: (DrillPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filtered = remember(uiState.selectedCategory) {
        if (uiState.selectedCategory == DrillCategory.ALL) {
            CarromDrills.presets
        } else {
            CarromDrills.presets.filter { it.category == uiState.selectedCategory }
        }
    }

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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ShotsHeroBanner(
                    clearedCount = uiState.clearedDrillIds.size,
                    totalCount = CarromDrills.presets.size,
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DrillCategory.entries.forEach { category ->
                        val selected = uiState.selectedCategory == category
                        FilterChip(
                            selected = selected,
                            onClick = { onCategorySelect(category) },
                            label = { Text(category.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = BrassGold,
                                containerColor = WalnutCard,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = WalnutOutline,
                                selectedBorderColor = BrassGold,
                            ),
                            modifier = Modifier.testTag("filter_chip_${category.name.lowercase()}"),
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { preset ->
                DrillCard(
                    preset = preset,
                    isCleared = uiState.clearedDrillIds.contains(preset.id),
                    bestShots = uiState.bestShotByDrill[preset.id],
                    onClick = { onSelectDrill(preset) },
                )
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun ShotsHeroBanner(
    clearedCount: Int,
    totalCount: Int,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_carrom_1798597845358)
    } else {
        null
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, WalnutOutline),
        color = WalnutCard,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 8.2f),
        ) {
            AsyncImage(
                model = R.drawable.img_hero_carrom_1798597845358,
                contentDescription = stringResource(R.string.hero_banner_desc),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Rich bottom-left gradient scrim for sharp legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x33140D09),
                                Color(0xC9140D09),
                                Color(0xF2140D09),
                            )
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    color = BrassGold.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = "$clearedCount / $totalCount ${stringResource(R.string.label_cleared)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BrassGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.shots_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.shots_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DrillCard(
    preset: DrillPreset,
    isCleared: Boolean,
    bestShots: Int?,
    onClick: () -> Unit,
) {
    val diffColor = when (preset.difficulty) {
        DrillDifficulty.EASY -> LaserEmerald
        DrillDifficulty.MEDIUM -> LaserAmber
        DrillDifficulty.HARD -> Color(0xFFFF8C42)
        DrillDifficulty.PRO -> FoulCoral
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("drill_card_${preset.id}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = WalnutCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (isCleared) LaserEmerald.copy(alpha = 0.5f) else WalnutOutline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Live mini Canvas board preview of this shot preset
            MiniBoardThumbnail(
                preset = preset,
                modifier = Modifier
                    .size(78.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = diffColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = preset.difficulty.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = diffColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = "PAR ${preset.parShots}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isCleared) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = stringResource(R.string.label_cleared),
                            tint = LaserEmerald,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }

                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GpsFixed,
                            contentDescription = null,
                            tint = BrassGold,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${preset.recommendedBounce}x guide",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassGold,
                        )
                    }
                    if (bestShots != null) {
                        Text(
                            text = "Best: $bestShots",
                            style = MaterialTheme.typography.labelSmall,
                            color = LaserEmerald,
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.action_load_shot),
                tint = BrassGold,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun MiniBoardThumbnail(preset: DrillPreset, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val pad = w * 0.09f
        val inner = w - pad * 2f

        drawRoundRect(FrameMid, size = Size(w, w), cornerRadius = CornerRadius(w * 0.14f, w * 0.14f))
        drawRoundRect(
            brush = Brush.radialGradient(listOf(BirchLight, BirchMid)),
            topLeft = Offset(pad, pad),
            size = Size(inner, inner),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        )

        // Pockets
        val pR = BoardGeometry.POCKET_RADIUS * inner * 1.1f
        BoardGeometry.pockets.forEach { p ->
            drawCircle(PocketWell, pR, Offset(pad + p.x * inner, pad + p.y * inner))
        }

        // Baseline indicator
        val by = pad + BoardGeometry.BASELINE_Y * inner
        drawLine(
            Color(0x66241710),
            Offset(pad + BoardGeometry.BASELINE_MIN_X * inner, by),
            Offset(pad + BoardGeometry.BASELINE_MAX_X * inner, by),
            strokeWidth = 2f,
        )

        // Pieces
        preset.pieces.forEach { piece ->
            val center = Offset(pad + piece.pos.x * inner, pad + piece.pos.y * inner)
            val r = (piece.radius * inner * 1.25f).coerceAtLeast(3.2f)
            if (piece.isHighlightedTarget) {
                drawCircle(LaserAmber.copy(alpha = 0.65f), r * 1.45f, center)
            }
            val color = when (piece.type) {
                PieceType.WHITE -> CoinWhiteTop
                PieceType.BLACK -> CoinBlackMid
                PieceType.QUEEN -> CoinQueenTop
                PieceType.STRIKER -> StrikerRing
            }
            drawCircle(Color(0x44000000), r, Offset(center.x + 1f, center.y + 1.5f))
            drawCircle(color, r, center)
        }
    }
}
