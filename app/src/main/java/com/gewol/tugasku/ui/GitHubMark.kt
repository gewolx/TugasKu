package com.gewol.tugasku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gewol.tugasku.R

/**
 * Mark GitHub putih di atas bidang gelap #181717, mengikuti panduan brand.
 * Tidak bergantung pada tema terang/gelap agar kontrasnya selalu aman.
 */
@Composable
fun GitHubMark(size: Dp, modifier: Modifier = Modifier) {
    val (ambient, spot) = softShadowColors()
    Box(
        modifier = modifier
            .size(size)
            .shadow(4.dp, CircleShape, ambientColor = ambient, spotColor = spot)
            .clip(CircleShape)
            .background(Color(0xFF181717)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_github),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.68f)
        )
    }
}
