package com.stc.common.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stc.common.ui.gemini.StcGeminiModelInfo
import com.stc.common.ui.theme.LocalStcColors

/**
 * Shared STC Suite Gemini model picker dropdown with:
 * - Dynamic model list populated from the user's BYOK Gemini API key
 * - `Recommended` badge and optional `Thinking` chip
 * - Raw model ID + muted API description per item
 * - Optional manual Refresh button with loading spinner
 * - Bottom "Use custom model ID" fallback for preview/unlisted models
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StcGeminiModelDropdown(
    label: String,
    selectedModelId: String,
    availableModels: List<StcGeminiModelInfo>,
    useCustomModel: Boolean,
    onSelectModel: (String) -> Unit,
    onToggleCustomModel: (Boolean) -> Unit,
    onCustomModelChange: (String) -> Unit,
    defaultPlaceholder: String,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    onRefreshModels: (() -> Unit)? = null,
    customLabel: String = "Custom Model ID"
) {
    val stcColors = LocalStcColors.current
    var dropdownExpanded by remember { mutableStateOf(false) }
    val matchedModel = remember(selectedModelId, availableModels) {
        availableModels.firstOrNull { it.id.equals(selectedModelId.trim(), ignoreCase = true) }
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = stcColors.textPrimary,
        unfocusedTextColor = stcColors.textPrimary,
        focusedBorderColor = stcColors.accent,
        unfocusedBorderColor = stcColors.outline,
        focusedLabelColor = stcColors.accent,
        unfocusedLabelColor = stcColors.textSecondary
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { dropdownExpanded = it },
                modifier = Modifier.weight(1f)
            ) {
                val fieldDisplayText = when {
                    useCustomModel -> "Custom model ID"
                    matchedModel != null -> matchedModel.displayName
                    selectedModelId.isNotBlank() -> selectedModelId
                    else -> defaultPlaceholder
                }

                OutlinedTextField(
                    value = fieldDisplayText,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text(label) },
                    supportingText = if (!useCustomModel && selectedModelId.isNotBlank()) {
                        {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = selectedModelId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = stcColors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (matchedModel?.isRecommended == true) {
                                    StcModelBadgeChip(
                                        label = "Recommended",
                                        containerColor = stcColors.accentContainer,
                                        contentColor = stcColors.onAccentContainer
                                    )
                                }
                                if (matchedModel?.thinking == true) {
                                    StcModelBadgeChip(
                                        label = "Thinking",
                                        containerColor = stcColors.surfaceVariant,
                                        contentColor = stcColors.textSecondary
                                    )
                                }
                            }
                        }
                    } else null,
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                    },
                    colors = textFieldColors,
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                    shape = RoundedCornerShape(12.dp),
                    containerColor = stcColors.surface,
                    border = BorderStroke(1.dp, stcColors.outlineVariant),
                    modifier = Modifier.heightIn(max = 360.dp)
                ) {
                    availableModels.forEach { model ->
                        val isSelected = !useCustomModel && selectedModelId.equals(model.id, ignoreCase = true)
                        DropdownMenuItem(
                            onClick = {
                                dropdownExpanded = false
                                onToggleCustomModel(false)
                                onSelectModel(model.id)
                            },
                            text = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = model.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) stcColors.accent else stcColors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (model.isRecommended) {
                                            StcModelBadgeChip(
                                                label = "Recommended",
                                                containerColor = stcColors.accentContainer,
                                                contentColor = stcColors.onAccentContainer
                                            )
                                        }
                                        if (model.thinking) {
                                            StcModelBadgeChip(
                                                label = "Thinking",
                                                containerColor = stcColors.surfaceVariant,
                                                contentColor = stcColors.textSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = model.id,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = stcColors.accent.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (model.description.isNotBlank()) {
                                        Text(
                                            text = model.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.5.sp,
                                            lineHeight = 15.sp,
                                            color = stcColors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = stcColors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null
                        )
                    }

                    HorizontalDivider(color = stcColors.outlineVariant.copy(alpha = 0.6f))

                    DropdownMenuItem(
                        onClick = {
                            dropdownExpanded = false
                            onToggleCustomModel(true)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = stcColors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Use custom model ID",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = stcColors.textPrimary
                                )
                                Text(
                                    text = "Enter a preview or unlisted model name manually",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = stcColors.textSecondary
                                )
                            }
                        },
                        trailingIcon = if (useCustomModel) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = stcColors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null
                    )
                }
            }

            if (onRefreshModels != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = stcColors.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, stcColors.outlineVariant)
                ) {
                    IconButton(
                        onClick = onRefreshModels,
                        enabled = !isLoading,
                        modifier = Modifier.size(48.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = stcColors.accent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh available models",
                                tint = stcColors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (useCustomModel) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = selectedModelId,
                onValueChange = onCustomModelChange,
                label = { Text(customLabel) },
                placeholder = { Text(defaultPlaceholder) },
                singleLine = true,
                colors = textFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun StcGeminiModelsStatusText(
    modelCount: Int,
    lastFetchedAt: Long,
    hasApiKey: Boolean,
    errorMessage: String?,
    modifier: Modifier = Modifier
) {
    val stcColors = LocalStcColors.current
    when {
        !errorMessage.isNullOrBlank() -> {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = stcColors.amber,
                modifier = modifier
            )
        }
        lastFetchedAt > 0L -> {
            Text(
                text = "$modelCount compatible models loaded from your API key.",
                style = MaterialTheme.typography.bodySmall,
                color = stcColors.textSecondary,
                modifier = modifier
            )
        }
        !hasApiKey -> {
            Text(
                text = "Showing default models. Save your Gemini API key to load live models.",
                style = MaterialTheme.typography.bodySmall,
                color = stcColors.textSecondary,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun StcModelBadgeChip(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
