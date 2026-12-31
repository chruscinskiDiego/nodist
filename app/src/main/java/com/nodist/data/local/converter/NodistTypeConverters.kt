package com.nodist.data.local.converter

import androidx.room.TypeConverter
import com.nodist.domain.model.BlockReason

class NodistTypeConverters {

    @TypeConverter
    fun fromBlockReason(reason: BlockReason): String = reason.name

    @TypeConverter
    fun toBlockReason(value: String): BlockReason = BlockReason.valueOf(value)
}
