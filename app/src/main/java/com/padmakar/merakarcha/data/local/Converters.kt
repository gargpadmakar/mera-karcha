package com.padmakar.merakarcha.data.local

import androidx.room.TypeConverter
import com.padmakar.merakarcha.domain.model.PaymentMode

class Converters {
    @TypeConverter
    fun fromPaymentMode(mode: PaymentMode): String = mode.storageKey

    @TypeConverter
    fun toPaymentMode(value: String): PaymentMode = PaymentMode.fromKey(value)
}
