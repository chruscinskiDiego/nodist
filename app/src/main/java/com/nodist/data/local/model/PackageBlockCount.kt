package com.nodist.data.local.model

import androidx.room.ColumnInfo

data class PackageBlockCount(
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "blocked_count")
    val blockedCount: Int
)
