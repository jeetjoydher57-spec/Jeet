package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.carrom.BoardGeometry
import com.example.carrom.CarromUiState
import com.example.carrom.DragStyle
import com.example.carrom.GameMode
import com.example.carrom.QueenState
import com.example.ui.components.CarromBoardCanvas
import com.example.ui.theme.BoardRed
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CoinBlackMid
import com.example.ui.theme.CoinQueenTop
import com.example.ui.theme.CoinWhiteTop
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.FoulCoral
import com.example.ui.theme.LaserAmber
import com.example.ui.theme.LaserEmerald
import com.example.ui.theme.WalnutCard
import com.example.ui.theme.WalnutOutline
import com.example.ui.theme.WalnutSurfaceElevated
import kotlin.math.roundToInt

@Composable
fun BoardScreen(
    uiState: CarromUiState,
    onModeChange: (GameMode) -> Unit,
    onGuideDepthChange: (Int) -> Unit,
    onBaselineChange: (Float) -> Unit,
    onAimUpdate: (androidx.compose.ui.geometry.Offset?, Float) -> Unit,
    onShotRelease: () -> Unit,
    onAimCancel: () -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onNextDrill: () -> Unit,
    onExitDrill: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val boardDesc = stringResource(R.string.board_content_desc)
    val sliderDesc = stringResource(R.string.baseline_slider_desc)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF211610), EspressoBg, Color(0xFF0E0906))
                )
            ),
    ) {
        val isExpanded = maxWidth >= 760.dp

        if (isExpanded) {
            // Canonical supporting-pane layout for tablets / foldables
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.18f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CarromBoardCanvas(
                        pieces = uiState.pieces,
                        prediction = uiState.prediction,
                        settings = uiState.settings,
                        isMoving = uiState.isMoving,
                        isAiming = uiState.isAiming,
                        aimVector = uiState.aimVector,
                        aimPower = uiState.aimPower,
                        contentDescriptionText = boardDesc,
                        onAimUpdate = onAimUpdate,
                        onShotRelease = onShotRelease,
                        onAimCancel = onAimCancel,
                        onStrikerSlide = onBaselineChange,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .shadow(18.dp, RoundedCornerShape(22.dp)),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.82f)
                        .widthIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BoardHeaderAndModes(uiState, onModeChange, onExitDrill)
                    ScoreTelemetryStrip(uiState)
                    AimHudStatusBar(uiState)
                    BaselineControlCard(uiState.strikerBaselineX, !uiState.isMoving, sliderDesc, onBaselineChange)
                    GuideAndActionDock(uiState, onGuideDepthChange, onUndo, onReset)
                    DrillOrBoardCompletionCard(uiState, onReset, onNextDrill)
                }
            }
        } else {
            // Mobile-first vertical studio layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BoardHeaderAndModes(uiState, onModeChange, onExitDrill)
                ScoreTelemetryStrip(uiState)
                AimHudStatusBar(uiState)

                // Interactive square Carrom Board
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CarromBoardCanvas(
                        pieces = uiState.pieces,
                        prediction = uiState.prediction,
                        settings = uiState.settings,
                        isMoving = uiState.isMoving,
                        isAiming = uiState.isAiming,
                        aimVector = uiState.aimVector,
                        aimPower = uiState.aimPower,
                        contentDescriptionText = boardDesc,
                        onAimUpdate = onAimUpdate,
                        onShotRelease = onShotRelease,
                        onAimCancel = onAimCancel,
                        onStrikerSlide = onBaselineChange,
                        modifier = Modifier.shadow(16.dp, RoundedCornerShape(18.dp)),
                    )
                }

                // Inline completion banner for drills / full rack clear
                AnimatedVisibility(
                    visible = uiState.drillCleared || uiState.boardCleared,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                ) {
                    DrillOrBoardCompletionCard(uiState, onReset, onNextDrill)
                }

                BaselineControlCard(uiState.strikerBaselineX, !uiState.isMoving, sliderDesc, onBaselineChange)
                GuideAndActionDock(uiState, onGuideDepthChange, onUndo, onReset)

                // Subtle gesture hint
                Text(
                    text = if (uiState.settings.dragStyle == DragStyle.PULL_BACK) {
                        stringResource(R.string.action_shoot_hint)
                    } else {
                        stringResource(R.string.action_point_hint)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                )
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun BoardHeaderAndModes(
    uiState: CarromUiState,
    onModeChange: (GameMode) -> Unit,
    onExitDrill: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (uiState.gameMode == GameMode.DRILL && uiState.activeDrill != null) {
                        uiState.activeDrill.title
                    } else {
                        stringResource(R.string.app_name)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (uiState.gameMode == GameMode.DRILL && uiState.activeDrill != null) {
                Text(
                    text = "Par ${uiState.activeDrill.parShots} • Shot ${uiState.drillAttempts}",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrassGold,
                )
            }
        }

        if (uiState.gameMode == GameMode.DRILL) {
            IconButton(
                onClick = onExitDrill,
                modifier = Modifier.testTag("exit_drill_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_exit_drill),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            // Mode segmented pill
            Surface(
                color = WalnutCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, WalnutOutline),
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    listOf(
                        GameMode.PRACTICE to stringResource(R.string.mode_practice),
                        GameMode.MATCH to stringResource(R.string.mode_match),
                    ).forEach { (mode, label) ->
                        val selected = uiState.gameMode == mode
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier
                                .testTag("mode_${mode.name.lowercase()}_chip")
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { onModeChange(mode) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp)
                                    .height(48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreTelemetryStrip(uiState: CarromUiState) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        color = WalnutCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, WalnutOutline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScoreCoinPill(
                color = CoinWhiteTop,
                label = stringResource(R.string.label_white),
                count = uiState.whitePocketed,
                active = uiState.gameMode == GameMode.MATCH && uiState.currentTurnIsWhite,
            )
            ScoreCoinPill(
                color = CoinBlackMid,
                ringColor = MaterialTheme.colorScheme.outline,
                label = stringResource(R.string.label_black),
                count = uiState.blackPocketed,
                active = uiState.gameMode == GameMode.MATCH && !uiState.currentTurnIsWhite,
            )
            QueenStatusPill(uiState.queenState)
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${uiState.streak}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (uiState.streak > 0) LaserEmerald else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.label_streak),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScoreCoinPill(
    color: Color,
    label: String,
    count: Int,
    active: Boolean,
    ringColor: Color = Color.Transparent,
) {
    Surface(
        color = if (active) WalnutSurfaceElevated else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        border = if (active) BorderStroke(1.dp, BrassGold) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                modifier = Modifier.size(16.dp),
                shape = CircleShape,
                color = color,
                border = BorderStroke(1.dp, if (ringColor != Color.Transparent) ringColor else color.copy(alpha = 0.6f)),
            ) {}
            Column {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QueenStatusPill(queenState: QueenState) {
    val label = when (queenState) {
        QueenState.ON_BOARD -> "Live"
        QueenState.PENDING_COVER -> "Cover!"
        QueenState.COVERED_WHITE -> "W +3"
        QueenState.COVERED_BLACK -> "B +3"
    }
    val tint = when (queenState) {
        QueenState.ON_BOARD -> MaterialTheme.colorScheme.onSurfaceVariant
        QueenState.PENDING_COVER -> LaserAmber
        QueenState.COVERED_WHITE, QueenState.COVERED_BLACK -> LaserEmerald
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            modifier = Modifier.size(16.dp),
            shape = CircleShape,
            color = CoinQueenTop,
            border = BorderStroke(1.dp, BrassGold),
        ) {}
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tint,
            )
            Text(
                text = stringResource(R.string.label_queen),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AimHudStatusBar(uiState: CarromUiState) {
    val showTelemetry = uiState.isAiming && uiState.aimVector != null
    val hasBanner = uiState.bannerMessage != null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .height(34.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            showTelemetry -> {
                val pred = uiState.prediction
                val locked = pred.lockedPocketIndex != null
                val scratch = pred.strikerScratchPocketIndex != null
                val borderColor = when {
                    scratch -> FoulCoral
                    locked -> LaserEmerald
                    else -> WalnutOutline
                }
                val bgColor = when {
                    scratch -> Color(0xFF3E181B)
                    locked -> Color(0xFF10362C)
                    else -> WalnutSurfaceElevated
                }
                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, borderColor),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "${pred.angleDegrees.roundToInt()}°",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "PWR ${(uiState.aimPower * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                uiState.aimPower > 0.78f -> FoulCoral
                                uiState.aimPower > 0.42f -> LaserAmber
                                else -> LaserEmerald
                            },
                        )
                        if (locked) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CenterFocusStrong,
                                    contentDescription = null,
                                    tint = LaserEmerald,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.status_pocket_lock),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LaserEmerald,
                                )
                            }
                        } else if (scratch) {
                            Text(
                                text = "FOUL RISK",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = FoulCoral,
                            )
                        } else if (pred.bounceCount > 0) {
                            Text(
                                text = "${pred.bounceCount}x BANK",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGold,
                            )
                        }
                    }
                }
            }

            hasBanner -> {
                val color = when {
                    uiState.bannerIsError -> FoulCoral
                    uiState.bannerIsSuccess -> LaserEmerald
                    else -> BrassGold
                }
                Surface(
                    color = WalnutSurfaceElevated,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (uiState.bannerIsError) {
                            Icon(Icons.Filled.Warning, null, tint = FoulCoral, modifier = Modifier.size(14.dp))
                        } else if (uiState.bannerIsSuccess) {
                            Icon(Icons.Filled.CheckCircle, null, tint = LaserEmerald, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = uiState.bannerMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = color,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BaselineControlCard(
    strikerX: Float,
    enabled: Boolean,
    sliderDesc: String,
    onBaselineChange: (Float) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        color = WalnutCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, WalnutOutline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(modifier = Modifier.size(12.dp), shape = CircleShape, color = BoardRed) {}
            Slider(
                value = strikerX,
                onValueChange = onBaselineChange,
                valueRange = BoardGeometry.BASELINE_MIN_X..BoardGeometry.BASELINE_MAX_X,
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = CoinWhiteTop,
                    activeTrackColor = BrassGold,
                    inactiveTrackColor = WalnutOutline,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("striker_baseline_slider")
                    .semantics { contentDescription = sliderDesc },
            )
            Surface(modifier = Modifier.size(12.dp), shape = CircleShape, color = BoardRed) {}
        }
    }
}

@Composable
private fun GuideAndActionDock(
    uiState: CarromUiState,
    onGuideDepthChange: (Int) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Quick laser bounce guide depth selector
        Surface(
            modifier = Modifier.weight(1f),
            color = WalnutCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, WalnutOutline),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val options = listOf(
                    0 to stringResource(R.string.guide_off),
                    1 to stringResource(R.string.guide_1x),
                    2 to stringResource(R.string.guide_2x),
                    3 to stringResource(R.string.guide_3x),
                )
                options.forEach { (depth, label) ->
                    val selected = uiState.settings.guideDepth == depth
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        border = if (selected) BorderStroke(1.dp, LaserEmerald.copy(alpha = 0.7f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("guide_depth_$depth")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onGuideDepthChange(depth) },
                    ) {
                        Box(
                            modifier = Modifier.height(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) LaserEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Undo button
        FilledTonalButton(
            onClick = onUndo,
            enabled = uiState.canUndo,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("undo_shot_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = stringResource(R.string.action_undo),
                modifier = Modifier.size(20.dp),
            )
        }

        // Reset button
        FilledTonalButton(
            onClick = onReset,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("reset_board_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.action_reset),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun DrillOrBoardCompletionCard(
    uiState: CarromUiState,
    onReset: () -> Unit,
    onNextDrill: () -> Unit,
) {
    if (!uiState.drillCleared && !uiState.boardCleared) return
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        color = Color(0xFF10362C),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, LaserEmerald),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (uiState.drillCleared) {
                        stringResource(R.string.status_drill_cleared)
                    } else {
                        stringResource(R.string.status_board_cleared)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = LaserEmerald,
                )
                Text(
                    text = if (uiState.drillCleared) {
                        "Shots: ${uiState.drillAttempts} (Par ${uiState.activeDrill?.parShots ?: 1})"
                    } else {
                        "Total shots: ${uiState.totalShots}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onReset,
                    border = BorderStroke(1.dp, LaserEmerald.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("retry_button"),
                ) {
                    Text(stringResource(R.string.action_retry), color = LaserEmerald)
                }
                if (uiState.drillCleared) {
                    Button(
                        onClick = onNextDrill,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LaserEmerald,
                            contentColor = Color(0xFF071F18),
                        ),
                        modifier = Modifier.testTag("next_drill_button"),
                    ) {
                        Text(stringResource(R.string.action_next_drill))
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
