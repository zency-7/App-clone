package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.SpaceCatalog
import java.io.File

@Composable
fun SpaceIconBadge(
    iconKey: String,
    customIconPath: String?,
    accentColor: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    cornerRadius: Dp = 15.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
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
        if (!customIconPath.isNullOrEmpty() && File(customIconPath).exists()) {
            AsyncImage(
                model = File(customIconPath),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            )
        } else {
            Icon(
                imageVector = SpaceCatalog.iconForKey(iconKey),
                contentDescription = contentDescription,
                tint = accentColor,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}
