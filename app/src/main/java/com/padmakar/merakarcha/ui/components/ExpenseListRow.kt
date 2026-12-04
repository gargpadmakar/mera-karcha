@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.padmakar.merakarcha.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.domain.model.ExpenseWithCategory
import com.padmakar.merakarcha.domain.util.DateGroupingUtils
import com.padmakar.merakarcha.domain.util.IndianCurrencyFormatter
import com.padmakar.merakarcha.ui.theme.MeraTheme
import com.padmakar.merakarcha.ui.theme.MotionTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseListRow(
    item: ExpenseWithCategory,
    indexInList: Int,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    sharedKeyPrefix: String = "expense"
) {
    val colors = MeraTheme.colors
    val expense = item.expense
    val category = item.category

    // Staggered spring-overshoot entrance
    val entranceAlpha = remember(expense.id) { Animatable(0f) }
    val entranceOffsetY = remember(expense.id) { Animatable(26f) }

    LaunchedEffect(expense.id) {
        val cappedIndex = indexInList.coerceAtMost(MotionTokens.MAX_STAGGER_ITEMS)
        delay((cappedIndex * MotionTokens.STAGGER_STEP_MS).toLong())
        launch {
            entranceAlpha.animateTo(1f, tween(durationMillis = 240))
        }
        launch {
            entranceOffsetY.animateTo(0f, MotionTokens.BouncySpring)
        }
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        }
    )

    val isSwiping = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
    val trashScale by animateFloatAsState(
        targetValue = if (isSwiping) 1.18f else 0.85f,
        animationSpec = MotionTokens.BouncySpring,
        label = "swipe_trash_scale"
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        modifier = modifier
            .graphicsLayer {
                alpha = entranceAlpha.value
                translationY = entranceOffsetY.value
            }
            .testTag("expense_row_${expense.id}"),
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.danger.copy(alpha = if (isSwiping) 0.92f else 0.22f))
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_expense),
                    tint = Color.White,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            scaleX = trashScale
                            scaleY = trashScale
                        }
                )
            }
        }
    ) {
        with(sharedTransitionScope) {
            PremiumCard(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "${sharedKeyPrefix}_card_${expense.id}"),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryAvatar(
                        category = category,
                        modifier = Modifier.sharedElement(
                            state = rememberSharedContentState(key = "${sharedKeyPrefix}_avatar_${expense.id}"),
                            animatedVisibilityScope = animatedVisibilityScope
                        ),
                        size = 44.dp,
                        iconSize = 20.dp
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = expense.note.ifBlank { category.name },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                            Text(
                                text = DateGroupingUtils.formatTime(expense.timestampMillis),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted
                            )
                            PaymentModeBadge(mode = expense.paymentMode)
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = IndianCurrencyFormatter.formatPaise(expense.amountPaise),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier.sharedElement(
                            state = rememberSharedContentState(key = "${sharedKeyPrefix}_amount_${expense.id}"),
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentModeBadge(
    mode: com.padmakar.merakarcha.domain.model.PaymentMode,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = mode.storageKey,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary
        )
    }
}
