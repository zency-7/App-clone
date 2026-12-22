package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.SpaceCatalog
import com.example.util.InstalledAppsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SpaceIconBadge(
    iconKey: String,
    customIconPath: String?,
    accentColor: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    cornerRadius: Dp = 15.dp,
    packageName: String? = null,
    workUserSerial: Long? = null
) {
    val context = LocalContext.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val bgBrush = remember(accentColor) {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.20f),
                accentColor.copy(alpha = 0.06f)
            )
        )
    }

    val hasCustomPhoto = !customIconPath.isNullOrEmpty()
    val shouldUseRealAppIcon = !hasCustomPhoto && !packageName.isNullOrBlank() && iconKey == "app_real"

    // Immediate memory-cache hit prevents pop-in and lag while scrolling
    var appBitmap by remember(packageName, workUserSerial, shouldUseRealAppIcon) {
        mutableStateOf<Bitmap?>(
            if (shouldUseRealAppIcon && packageName != null) {
                InstalledAppsHelper.getCachedAppIcon(packageName, workUserSerial)
            } else {
                null
            }
        )
    }

    LaunchedEffect(packageName, workUserSerial, shouldUseRealAppIcon) {
        if (shouldUseRealAppIcon && packageName != null && appBitmap == null) {
            appBitmap = withContext(Dispatchers.IO) {
                InstalledAppsHelper.loadAndCacheAppIcon(context, packageName, workUserSerial, 96)
            }
        }
    }

    val imageBitmap = remember(appBitmap) { appBitmap?.asImageBitmap() }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, accentColor.copy(alpha = 0.42f), shape),
        contentAlignment = Alignment.Center
    ) {
        when {
            hasCustomPhoto -> {
                AsyncImage(
                    model = remember(customIconPath) { File(customIconPath!!) },
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            imageBitmap != null -> {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = SpaceCatalog.iconForKey(iconKey),
                    contentDescription = contentDescription,
                    tint = accentColor,
                    modifier = Modifier.size(size * 0.48f)
                )
            }
        }
    }
}
