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
    val shape = RoundedCornerShape(cornerRadius)
    val shouldUseRealAppIcon = !packageName.isNullOrBlank() &&
        customIconPath.isNullOrEmpty() &&
        iconKey == "app_real"

    var appBitmap by remember(packageName, workUserSerial, shouldUseRealAppIcon) {
        mutableStateOf<Bitmap?>(null)
    }

    LaunchedEffect(packageName, workUserSerial, shouldUseRealAppIcon) {
        if (shouldUseRealAppIcon && packageName != null) {
            appBitmap = withContext(Dispatchers.IO) {
                InstalledAppsHelper.loadAppIconDrawable(context, packageName, workUserSerial)
                    ?.let { InstalledAppsHelper.drawableToBitmap(it, 144) }
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.20f),
                        accentColor.copy(alpha = 0.06f)
                    )
                )
            )
            .border(1.dp, accentColor.copy(alpha = 0.42f), shape),
        contentAlignment = Alignment.Center
    ) {
        when {
            !customIconPath.isNullOrEmpty() && File(customIconPath).exists() -> {
                AsyncImage(
                    model = File(customIconPath),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                )
            }
            appBitmap != null -> {
                Image(
                    bitmap = appBitmap!!.asImageBitmap(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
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
