package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Decodes and center-crops a user-selected Photo Picker URI into a compact Base64 JPEG
 * string suitable for safe Firestore storage inside `photoData` (<= 120,000 chars).
 */
fun encodeAvatarUriToBase64(context: Context, uri: Uri, targetSizePx: Int = 224): String? =
    runCatching {
        val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxDim = maxOf(info.size.width, info.size.height)
                if (maxDim > targetSizePx * 2) {
                    decoder.setTargetSampleSize(maxDim / targetSizePx)
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } ?: return@runCatching null

        val minSide = min(rawBitmap.width, rawBitmap.height).coerceAtLeast(1)
        val x = ((rawBitmap.width - minSide) / 2).coerceAtLeast(0)
        val y = ((rawBitmap.height - minSide) / 2).coerceAtLeast(0)
        val square = Bitmap.createBitmap(rawBitmap, x, y, minSide, minSide)
        val scaled = if (minSide > targetSizePx) {
            Bitmap.createScaledBitmap(square, targetSizePx, targetSizePx, true)
        } else {
            square
        }

        var quality = 78
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 12
        } while (bytes.size > 75_000 && quality >= 30)

        if (scaled !== square) scaled.recycle()
        if (square !== rawBitmap) square.recycle()
        rawBitmap.recycle()

        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        if (encoded.length <= 135_000) encoded else null
    }.getOrNull()

@Composable
fun StudentAvatar(
    displayName: String,
    photoData: String = "",
    photoUrl: String = "",
    size: Dp = 48.dp,
    borderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
    modifier: Modifier = Modifier
) {
    val decodedBitmap = remember(photoData) {
        if (photoData.isBlank()) null
        else runCatching {
            val bytes = Base64.decode(photoData, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    val initials = remember(displayName) {
        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "RA"
        }
    }

    Surface(
        shape = CircleShape,
        border = BorderStroke(1.5.dp, borderColor),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier.size(size)
    ) {
        when {
            decodedBitmap != null -> {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = "$displayName এর প্রোফাইল ছবি",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            photoUrl.isNotBlank() -> {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "$displayName এর প্রোফাইল ছবি",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            else -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
                                )
                            )
                        )
                ) {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.34f).sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
