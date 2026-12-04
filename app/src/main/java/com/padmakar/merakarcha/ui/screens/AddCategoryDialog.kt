package com.padmakar.merakarcha.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.ui.components.CategoryVisuals
import com.padmakar.merakarcha.ui.components.GradientPrimaryButton
import com.padmakar.merakarcha.ui.theme.MeraTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, iconKey: String, startHex: Long, endHex: Long) -> Unit
) {
    val colors = MeraTheme.colors
    var name by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf(CategoryVisuals.customIconKeys.first()) }
    var selectedGradientIndex by remember { mutableIntStateOf(0) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceCard)
                .border(1.dp, colors.cardBorderBrush, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Text(
                text = stringResource(R.string.dialog_new_category),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 24) name = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.hint_category_name),
                        color = colors.textMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentStart,
                    unfocusedBorderColor = colors.borderSubtle,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.accentEnd
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.label_pick_icon),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryVisuals.customIconKeys.forEach { key ->
                    val isSelected = key == selectedIconKey
                    val preset = CategoryVisuals.gradientPresets[selectedGradientIndex]
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    Brush.linearGradient(
                                        listOf(Color(preset.startHex), Color(preset.endHex))
                                    )
                                } else {
                                    Brush.linearGradient(
                                        listOf(colors.surfaceElevated, colors.surfaceElevated)
                                    )
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) Color.White.copy(alpha = 0.35f) else colors.borderSubtle,
                                shape = CircleShape
                            )
                            .clickable { selectedIconKey = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = CategoryVisuals.iconForKey(key),
                            contentDescription = key,
                            tint = if (isSelected) Color.White else colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.label_pick_gradient),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CategoryVisuals.gradientPresets.forEachIndexed { idx, preset ->
                    val selected = idx == selectedGradientIndex
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(preset.startHex), Color(preset.endHex))
                                )
                            )
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) colors.textPrimary else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { selectedGradientIndex = idx }
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.size(8.dp))
                GradientPrimaryButton(
                    text = stringResource(R.string.action_create),
                    enabled = name.isNotBlank(),
                    onClick = {
                        val preset = CategoryVisuals.gradientPresets[selectedGradientIndex]
                        onCreate(name.trim(), selectedIconKey, preset.startHex, preset.endHex)
                    }
                )
            }
        }
    }
}
