package com.hikmat.familytree.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.hikmat.familytree.data.photos.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class AvatarPreset(
    val id: String,
    val title: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val initialLabel: String
)

object AvatarPresets {
    val all = listOf(
        AvatarPreset("elder_man_1", "Grandfather", Color(0xFF4A6B5D), Color(0xFF8CD5B7), "👴"),
        AvatarPreset("elder_woman_1", "Grandmother", Color(0xFF8F4C38), Color(0xFFFFDBD1), "👵"),
        AvatarPreset("adult_man_1", "Father/Uncle", Color(0xFF2E5A88), Color(0xFFB9D7F9), "👨"),
        AvatarPreset("adult_woman_1", "Mother/Aunt", Color(0xFF7A4069), Color(0xFFF7D1E8), "👩"),
        AvatarPreset("adult_man_2", "Male Relative", Color(0xFF355E3B), Color(0xFFBCE0C5), "🧔"),
        AvatarPreset("young_woman_1", "Daughter/Sister", Color(0xFFC05621), Color(0xFFFEEBC8), "👱‍♀️"),
        AvatarPreset("young_man_1", "Son/Brother", Color(0xFF2B6CB0), Color(0xFFBEE3F8), "👱‍♂️"),
        AvatarPreset("child_girl_1", "Granddaughter/Girl", Color(0xFFB83280), Color(0xFFFED7E2), "👧"),
        AvatarPreset("child_boy_1", "Grandson/Boy", Color(0xFF2C7A7B), Color(0xFFB2F5EA), "👦")
    )

    fun getPreset(id: String): AvatarPreset {
        return all.find { it.id == id } ?: all[0]
    }
}

@Composable
fun AvatarBadge(
    avatarId: String,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    showBorder: Boolean = true,
    photoPath: String? = null
) {
    val preset = AvatarPresets.getPreset(avatarId)
    val context = LocalContext.current
    val density = LocalDensity.current
    val maxSidePx = with(density) { size.roundToPx() }.coerceAtLeast(64)
    // Decoded off the main thread; falls back to the preset avatar while loading or if missing.
    val photo by produceState<ImageBitmap?>(initialValue = null, photoPath, maxSidePx) {
        value = withContext(Dispatchers.IO) {
            PhotoStore.load(context, photoPath, maxSidePx)?.asImageBitmap()
        }
    }
    val initials = name.trim().split(" ")
        .filter { it.isNotEmpty() }
        .take(2)
        .map { it.first().uppercase() }
        .joinToString("")
        .ifEmpty { "?" }

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (showBorder) {
                    Modifier.border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(preset.primaryColor, preset.secondaryColor)
                        ),
                        shape = CircleShape
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(preset.secondaryColor.copy(alpha = 0.5f), preset.primaryColor)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        val image = photo
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = "Photo of $name",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (preset.initialLabel.isNotEmpty()) {
            // Show emoji or clean initials
            Text(
                text = preset.initialLabel,
                fontSize = (size.value * 0.48f).sp
            )
        } else {
            Text(
                text = initials,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.4f).sp
            )
        }
    }
}
