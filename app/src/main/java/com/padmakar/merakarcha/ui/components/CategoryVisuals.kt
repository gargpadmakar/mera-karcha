package com.padmakar.merakarcha.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.padmakar.merakarcha.domain.model.Category
import com.padmakar.merakarcha.domain.model.PaymentMode

data class GradientPreset(
    val startHex: Long,
    val endHex: Long
)

object CategoryVisuals {

    val customIconKeys = listOf(
        "food",
        "travel",
        "groceries",
        "bills",
        "shopping",
        "rent",
        "health",
        "entertainment",
        "fitness",
        "coffee",
        "education",
        "tech",
        "gift",
        "other"
    )

    val gradientPresets = listOf(
        GradientPreset(0xFF8B5CF6, 0xFFEC4899),
        GradientPreset(0xFFF97316, 0xFFEF4444),
        GradientPreset(0xFF06B6D4, 0xFF3B82F6),
        GradientPreset(0xFF10B981, 0xFF14B8A6),
        GradientPreset(0xFFD946EF, 0xFF7C3AED),
        GradientPreset(0xFFF43F5E, 0xFFFB923C),
        GradientPreset(0xFF6366F1, 0xFF2563EB),
        GradientPreset(0xFFEAB308, 0xFFF97316)
    )

    fun iconForKey(key: String): ImageVector = when (key.lowercase()) {
        "food" -> Icons.Rounded.Restaurant
        "travel" -> Icons.Rounded.DirectionsCar
        "groceries" -> Icons.Rounded.ShoppingBasket
        "bills" -> Icons.Rounded.Bolt
        "shopping" -> Icons.Rounded.ShoppingBag
        "rent" -> Icons.Rounded.Home
        "health" -> Icons.Rounded.MedicalServices
        "entertainment" -> Icons.Rounded.Movie
        "fitness" -> Icons.Rounded.FitnessCenter
        "coffee" -> Icons.Rounded.LocalCafe
        "education" -> Icons.Rounded.AutoStories
        "tech" -> Icons.Rounded.Devices
        "gift" -> Icons.Rounded.CardGiftcard
        else -> Icons.Rounded.Category
    }

    fun iconForPaymentMode(mode: PaymentMode): ImageVector = when (mode) {
        PaymentMode.UPI -> Icons.Rounded.QrCode2
        PaymentMode.CARD -> Icons.Rounded.CreditCard
        PaymentMode.CASH -> Icons.Rounded.Payments
    }

    fun gradientBrush(category: Category): Brush = Brush.linearGradient(
        colors = listOf(Color(category.colorStartHex), Color(category.colorEndHex)),
        start = Offset.Zero,
        end = Offset(120f, 120f)
    )
}

@Composable
fun CategoryAvatar(
    category: Category,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(CategoryVisuals.gradientBrush(category))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.22f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = CategoryVisuals.iconForKey(category.iconKey),
            contentDescription = category.name,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}
