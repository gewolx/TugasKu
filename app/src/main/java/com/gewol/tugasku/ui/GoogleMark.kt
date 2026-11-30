package com.gewol.tugasku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
 * Logo Google resmi empat warna di atas panel putih bersih.
 * Dipakai bersama [GitHubMark] supaya dua provider tampil konsisten.
 */
@Composable
fun GoogleMark(size: Dp, modifier: Modifier = Modifier) {
    val (ambient, spot) = softShadowColors()
    Box(
        modifier = modifier
            .size(size)
            .shadow(4.dp, CircleShape, ambientColor = ambient, spotColor = spot)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, Color(0xFFE8EAED), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_google),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(size * 0.68f)
        )
    }
}
