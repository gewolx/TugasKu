package com.gewol.tugasku.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import com.gewol.tugasku.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Avatar akun yang mengikuti foto Google.
 *
 * Prioritasnya: foto yang dipilih pengguna di aplikasi (tersimpan lokal per
 * akun), lalu URL foto dari akun Google/Firebase. URL dibaca langsung supaya
 * perubahan foto profil Google otomatis terlihat tanpa unduhan permanen.
 */
@Composable
fun ProfileAvatarImage(
    path: String?,
    url: String? = null,
    modifier: Modifier = Modifier,
    contentDescriptionRes: Int = R.string.cd_profile_photo
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path, url) {
        value = withContext(Dispatchers.IO) {
            when {
                !path.isNullOrBlank() -> runCatching {
                    BitmapFactory.decodeFile(path)?.asImageBitmap()
                }.getOrNull()

                !url.isNullOrBlank() -> runCatching {
                    val connection = URL(url).openConnection() as HttpURLConnection
                    connection.connectTimeout = 8_000
                    connection.readTimeout = 8_000
                    connection.instanceFollowRedirects = true
                    connection.inputStream.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()

                else -> null
            }
        }
    }

    Box(
        modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = stringResource(contentDescriptionRes),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
