package com.stc.common.ui.sync

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stc.common.ui.components.StcDialog
import com.stc.common.ui.theme.LocalStcColors
import com.stc.common.ui.theme.StcAdaptiveLayout
import java.text.DateFormat
import java.util.Date

/**
 * Display metadata for one side (This Device or Cloud Copy) in [StcConflictResolutionDialog].
 */
data class StcConflictSideSummary(
    val title: String,
    val deviceLabel: String,
    val lastModifiedMs: Long,
    val primaryStats: String,
    val secondaryStats: String = "",
    val revision: Long = 0L,
    val isRecommended: Boolean = false
)

/**
 * Reusable visual side-by-side Conflict Resolution dialog for STC puzzle apps (Sudoku, Cryptic, etc.).
 *
 * Each app supplies its own read-only board preview composable via [localPreview] and [remotePreview].
 * On tablets and landscape displays the two boards appear side-by-side at generous size; on phones
 * they still appear side-by-side for instant visual comparison, and tapping either board opens an
 * enlarged single-board view for inspecting fine pencil marks or clues.
 */
@Composable
fun StcConflictResolutionDialog(
    puzzleTitle: String,
    localSide: StcConflictSideSummary,
    remoteSide: StcConflictSideSummary,
    diffCount: Int = 0,
    onKeepLocal: () -> Unit,
    onKeepRemote: () -> Unit,
    onDismiss: () -> Unit,
    localPreview: @Composable (highlightDiffs: Boolean) -> Unit,
    remotePreview: @Composable (highlightDiffs: Boolean) -> Unit
) {
    val colors = LocalStcColors.current
    val windowInfo = StcAdaptiveLayout.rememberWindowInfo()
    var highlightDiffs by remember { mutableStateOf(diffCount > 0) }
    // null = side-by-side; "local" / "remote" = enlarged single-board inspection
    var zoomedSide by remember { mutableStateOf<String?>(null) }

    val dialogMaxWidth = if (windowInfo.isTablet || windowInfo.isLandscapeSplit) 760.dp else 560.dp

    StcDialog(
        onDismissRequest = onDismiss,
        title = "Sync Conflict · $puzzleTitle",
        maxWidth = dialogMaxWidth,
        footer = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val localPrimary = localSide.isRecommended && !remoteSide.isRecommended
                    val remotePrimary = remoteSide.isRecommended && !localSide.isRecommended

                    if (localPrimary) {
                        Button(
                            onClick = onKeepLocal,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            )
                        ) {
                            Text("Keep This Device", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onKeepLocal,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, colors.outline)
                        ) {
                            Text(
                                "Keep This Device",
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (remotePrimary || !localPrimary) {
                        Button(
                            onClick = onKeepRemote,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            )
                        ) {
                            Text("Keep Cloud Copy", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onKeepRemote,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, colors.outline)
                        ) {
                            Text(
                                "Keep Cloud Copy",
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Text(
                    text = "A backup of the replaced board is saved automatically in Version History.",
                    fontSize = 11.sp,
                    color = colors.textSecondary
                )
            }
        }
    ) {
        Text(
            text = "Both this device and Google Drive have separate progress for this puzzle. Choose which board to keep.",
            fontSize = 13.sp,
            color = colors.textSecondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (diffCount > 0) {
                FilterChip(
                    selected = highlightDiffs,
                    onClick = { highlightDiffs = !highlightDiffs },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Highlight differences ($diffCount)",
                            fontSize = 12.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentContainer,
                        selectedLabelColor = colors.onAccentContainer,
                        selectedLeadingIconColor = colors.onAccentContainer
                    )
                )
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            if (zoomedSide != null) {
                TextButton(onClick = { zoomedSide = null }) {
                    Text("Back to side-by-side", fontSize = 12.sp, color = colors.accent)
                }
            } else if (windowInfo.isPhonePortrait) {
                Text(
                    text = "Tap a board to zoom",
                    fontSize = 11.sp,
                    color = colors.textSecondary
                )
            }
        }

        val hasRecommendedBadge = localSide.isRecommended || remoteSide.isRecommended

        when (zoomedSide) {
            "local" -> {
                ConflictSideCard(
                    summary = localSide,
                    isCloud = false,
                    isZoomed = true,
                    reserveBadgeSlot = localSide.isRecommended,
                    onToggleZoom = { zoomedSide = null },
                    preview = { localPreview(highlightDiffs) }
                )
            }
            "remote" -> {
                ConflictSideCard(
                    summary = remoteSide,
                    isCloud = true,
                    isZoomed = true,
                    reserveBadgeSlot = remoteSide.isRecommended,
                    onToggleZoom = { zoomedSide = null },
                    preview = { remotePreview(highlightDiffs) }
                )
            }
            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ConflictSideCard(
                        summary = localSide,
                        isCloud = false,
                        isZoomed = false,
                        reserveBadgeSlot = hasRecommendedBadge,
                        onToggleZoom = { zoomedSide = "local" },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        preview = { localPreview(highlightDiffs) }
                    )
                    ConflictSideCard(
                        summary = remoteSide,
                        isCloud = true,
                        isZoomed = false,
                        reserveBadgeSlot = hasRecommendedBadge,
                        onToggleZoom = { zoomedSide = "remote" },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        preview = { remotePreview(highlightDiffs) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConflictSideCard(
    summary: StcConflictSideSummary,
    isCloud: Boolean,
    isZoomed: Boolean,
    reserveBadgeSlot: Boolean,
    onToggleZoom: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit
) {
    val colors = LocalStcColors.current
    val borderColor = if (summary.isRecommended) colors.accent else colors.outlineVariant

    Surface(
        color = colors.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (summary.isRecommended) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isCloud) Icons.Default.Cloud else Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = if (summary.isRecommended) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = summary.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isZoomed) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "Zoom board",
                        tint = colors.textSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onToggleZoom)
                    )
                }
            }

            if (reserveBadgeSlot) {
                Box(
                    modifier = Modifier.height(20.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (summary.isRecommended) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.verifiedGreen.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "More progress",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.verifiedGreen
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleZoom)
            ) {
                preview()
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (summary.deviceLabel.isNotBlank()) {
                    Text(
                        text = summary.deviceLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = summary.primaryStats,
                    fontSize = 11.sp,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (summary.secondaryStats.isNotBlank()) {
                    Text(
                        text = summary.secondaryStats,
                        fontSize = 10.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (summary.lastModifiedMs > 0L) {
                    Text(
                        text = formatSyncTimestamp(summary.lastModifiedMs),
                        fontSize = 10.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Reusable Version History / Pre-Sync Snapshot Recovery dialog (Layer 4 safety net).
 * Allows inspecting any saved pre-sync snapshot visually and restoring it with one tap.
 */
@Composable
fun StcSnapshotHistoryDialog(
    puzzleTitle: String,
    snapshots: List<StcSyncSnapshot>,
    onRestoreSnapshot: (StcSyncSnapshot) -> Unit,
    onDismiss: () -> Unit,
    snapshotPreview: (@Composable (StcSyncSnapshot) -> Unit)? = null
) {
    val colors = LocalStcColors.current
    val windowInfo = StcAdaptiveLayout.rememberWindowInfo()
    var selectedId by remember(snapshots) { mutableStateOf(snapshots.firstOrNull()?.id) }
    val selected = snapshots.firstOrNull { it.id == selectedId } ?: snapshots.firstOrNull()

    StcDialog(
        onDismissRequest = onDismiss,
        title = "Version History · $puzzleTitle",
        maxWidth = if (windowInfo.isTablet || windowInfo.isLandscapeSplit) 680.dp else 520.dp,
        footer = if (selected != null) {
            {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, colors.outline)
                    ) {
                        Text("Close", color = colors.textPrimary)
                    }
                    Button(
                        onClick = { onRestoreSnapshot(selected) },
                        modifier = Modifier.weight(1.4f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore Snapshot", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        } else null
    ) {
        if (snapshots.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "No previous snapshots saved for this puzzle yet.",
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
                Text(
                    text = "Snapshots are created automatically whenever a cloud sync or conflict resolution updates your board.",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }
        } else {
            Text(
                text = "Select a saved backup to preview or restore. Your current board will also be backed up before restoring.",
                fontSize = 12.sp,
                color = colors.textSecondary
            )

            if (selected != null && snapshotPreview != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (windowInfo.isTablet) 48.dp else 16.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    snapshotPreview(selected)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                snapshots.forEach { snap ->
                    val isSelected = snap.id == selected?.id
                    Surface(
                        color = if (isSelected) colors.accentContainer else colors.surfaceContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) colors.accent else colors.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedId = snap.id }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = snap.reason.ifBlank { "Saved before sync" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) colors.onAccentContainer else colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatSyncTimestamp(snap.savedAt),
                                    fontSize = 11.sp,
                                    color = if (isSelected) colors.onAccentContainer.copy(alpha = 0.85f) else colors.textSecondary
                                )
                            }
                            val metaLine = buildList {
                                if (snap.summary.isNotBlank()) add(snap.summary)
                                if (snap.deviceName.isNotBlank()) add(snap.deviceName)
                                if (snap.revision > 0L) add("rev ${snap.revision}")
                            }.joinToString(" · ")
                            if (metaLine.isNotBlank()) {
                                Text(
                                    text = metaLine,
                                    fontSize = 11.sp,
                                    color = if (isSelected) colors.onAccentContainer.copy(alpha = 0.85f) else colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatSyncTimestamp(epochMs: Long): String {
    return runCatching {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(epochMs))
    }.getOrDefault("")
}
