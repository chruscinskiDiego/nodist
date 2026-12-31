package com.nodist.ui.components

import android.content.pm.PackageManager
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.nodist.ui.theme.NodistSilver
import com.nodist.ui.theme.NodistSurfaceVariant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object AppIconCache {
    private const val MAX_ENTRIES = 60
    const val ICON_BITMAP_SIZE_PX = 96

    private val cache = object : LruCache<String, ImageBitmap>(MAX_ENTRIES) {}

    fun get(packageName: String): ImageBitmap? = synchronized(cache) {
        cache.get(packageName)
    }

    fun put(packageName: String, bitmap: ImageBitmap) {
        synchronized(cache) {
            cache.put(packageName, bitmap)
        }
    }
}

@Composable
fun AppIcon(
    packageName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 12.dp
) {
    val context = LocalContext.current
    val cachedInitial = if (packageName.isNotBlank()) AppIconCache.get(packageName) else null

    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = cachedInitial,
        key1 = packageName
    ) {
        if (packageName.isBlank()) {
            value = null
            return@produceState
        }
        val fromCache = AppIconCache.get(packageName)
        if (fromCache != null) {
            value = fromCache
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) {
            try {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                drawable.toBitmap(
                    width = AppIconCache.ICON_BITMAP_SIZE_PX,
                    height = AppIconCache.ICON_BITMAP_SIZE_PX
                ).asImageBitmap()
            } catch (_: PackageManager.NameNotFoundException) {
                null
            } catch (_: Exception) {
                null
            }
        }
        if (loaded != null) {
            AppIconCache.put(packageName, loaded)
        }
        value = loaded
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(NodistSurfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = iconBitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(4.dp)))
            )
        } else {
            Icon(
                imageVector = NodistIcons.AppFallback,
                contentDescription = contentDescription,
                tint = NodistSilver,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}
