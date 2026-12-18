package com.nopalarip.gesturerush.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Toys
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.ui.audio.UiSfx
import com.nopalarip.gesturerush.ui.theme.CreamBorder
import com.nopalarip.gesturerush.ui.theme.DeepNavyInk
import com.nopalarip.gesturerush.ui.theme.WarmWhiteSurface

val LocalUiSfx = staticCompositionLocalOf<(UiSfx) -> Unit> { {} }

data class CategoryVisualSpec(
    val fill: Color,
    val lip: Color,
    val ink: Color,
    val badgeFill: Color,
    val badgeInk: Color,
    val icon: ImageVector,
    val previewAssetPath: String
)

fun Category.visualSpec(): CategoryVisualSpec = when (this) {
    Category.HEALTH_AND_MEDICINE -> CategoryVisualSpec(
        fill = Color(0xFFFF6B6B),
        lip = Color(0xFFC92A2A),
        ink = Color.White,
        badgeFill = Color(0xFFC92A2A).copy(alpha = 0.28f),
        badgeInk = Color.White,
        icon = Icons.Rounded.LocalHospital,
        previewAssetPath = "cards/health_and_medicine/health_and_medicine_easy_01.webp"
    )
    Category.JOB -> CategoryVisualSpec(
        fill = Color(0xFF4F8BFF),
        lip = Color(0xFF2563EB),
        ink = Color.White,
        badgeFill = Color(0xFF1D4ED8).copy(alpha = 0.30f),
        badgeInk = Color.White,
        icon = Icons.Rounded.Work,
        previewAssetPath = "cards/job/job_easy_02.webp"
    )
    Category.TRANSPORTATION -> CategoryVisualSpec(
        fill = Color(0xFF29B6F6),
        lip = Color(0xFF0284C7),
        ink = Color.White,
        badgeFill = Color(0xFF0369A1).copy(alpha = 0.28f),
        badgeInk = Color.White,
        icon = Icons.Rounded.DirectionsCar,
        previewAssetPath = "cards/transportation/transportation_easy_01.webp"
    )
    Category.ANIMAL -> CategoryVisualSpec(
        fill = Color(0xFF34D399),
        lip = Color(0xFF059669),
        ink = Color(0xFF064E3B),
        badgeFill = Color(0xFF065F46).copy(alpha = 0.16f),
        badgeInk = Color(0xFF064E3B),
        icon = Icons.Rounded.Pets,
        previewAssetPath = "cards/animal/animal_easy_01.webp"
    )
    Category.SPORT_AND_EQUIPMENT -> CategoryVisualSpec(
        fill = Color(0xFFFF922B),
        lip = Color(0xFFD9480F),
        ink = Color.White,
        badgeFill = Color(0xFFD9480F).copy(alpha = 0.28f),
        badgeInk = Color.White,
        icon = Icons.Rounded.SportsSoccer,
        previewAssetPath = "cards/sport_and_equipment/sport_and_equipment_easy_01.webp"
    )
    Category.CRIME_AND_CRIMINALS -> CategoryVisualSpec(
        fill = Color(0xFF64748B),
        lip = Color(0xFF334155),
        ink = Color.White,
        badgeFill = Color(0xFF1E293B).copy(alpha = 0.32f),
        badgeInk = Color.White,
        icon = Icons.Rounded.Gavel,
        previewAssetPath = "cards/crime_and_criminals/crime_and_criminals_easy_01.webp"
    )
    Category.NUMBERS -> CategoryVisualSpec(
        fill = Color(0xFF9775FA),
        lip = Color(0xFF6741D9),
        ink = Color.White,
        badgeFill = Color(0xFF5F3DC4).copy(alpha = 0.30f),
        badgeInk = Color.White,
        icon = Icons.Rounded.Pin,
        previewAssetPath = "cards/numbers/numbers_easy_01.webp"
    )
    Category.COLORS -> CategoryVisualSpec(
        fill = Color(0xFFF06595),
        lip = Color(0xFFC2255C),
        ink = Color.White,
        badgeFill = Color(0xFFA61E4D).copy(alpha = 0.28f),
        badgeInk = Color.White,
        icon = Icons.Rounded.Palette,
        previewAssetPath = "cards/colors/colors_easy_01.webp"
    )
    Category.ALPHABET -> CategoryVisualSpec(
        fill = Color(0xFF6366F1),
        lip = Color(0xFF4338CA),
        ink = Color.White,
        badgeFill = Color(0xFF3730A3).copy(alpha = 0.30f),
        badgeInk = Color.White,
        icon = Icons.Rounded.Abc,
        previewAssetPath = "cards/alphabet/alphabet_easy_01.webp"
    )
    Category.SEASON_AND_WEATHER -> CategoryVisualSpec(
        fill = Color(0xFFFCC419),
        lip = Color(0xFFD97706),
        ink = Color(0xFF451A03),
        badgeFill = Color(0xFF92400E).copy(alpha = 0.16f),
        badgeInk = Color(0xFF451A03),
        icon = Icons.Rounded.WbSunny,
        previewAssetPath = "cards/season_and_weather/season_and_weather_easy_01.webp"
    )
    Category.BODY_PARTS -> CategoryVisualSpec(
        fill = Color(0xFF20C997),
        lip = Color(0xFF099268),
        ink = Color(0xFF053B2C),
        badgeFill = Color(0xFF087F5B).copy(alpha = 0.18f),
        badgeInk = Color(0xFF053B2C),
        icon = Icons.Rounded.AccessibilityNew,
        previewAssetPath = "cards/body_parts/body_parts_easy_01.webp"
    )
    Category.TOYS -> CategoryVisualSpec(
        fill = Color(0xFFFB7185),
        lip = Color(0xFFE11D48),
        ink = Color.White,
        badgeFill = Color(0xFFBE123C).copy(alpha = 0.28f),
        badgeInk = Color.White,
        icon = Icons.Rounded.Toys,
        previewAssetPath = "cards/toys/toys_easy_03.webp"
    )
    Category.OBJECTS_IN_SCHOOL -> CategoryVisualSpec(
        fill = Color(0xFF38BDF8),
        lip = Color(0xFF0284C7),
        ink = Color(0xFF082F49),
        badgeFill = Color(0xFF0369A1).copy(alpha = 0.18f),
        badgeInk = Color(0xFF082F49),
        icon = Icons.Rounded.School,
        previewAssetPath = "cards/objects_in_school/objects_in_school_easy_01.webp"
    )
    Category.PLACES -> CategoryVisualSpec(
        fill = Color(0xFF51CF66),
        lip = Color(0xFF2B8A3E),
        ink = Color(0xFF0E3F19),
        badgeFill = Color(0xFF2B8A3E).copy(alpha = 0.18f),
        badgeInk = Color(0xFF0E3F19),
        icon = Icons.Rounded.Place,
        previewAssetPath = "cards/places/places_easy_01.webp"
    )
    Category.FOODS -> CategoryVisualSpec(
        fill = Color(0xFFFF8787),
        lip = Color(0xFFE03131),
        ink = Color.White,
        badgeFill = Color(0xFFC92A2A).copy(alpha = 0.28f),
        badgeInk = Color.White,
        icon = Icons.Rounded.Restaurant,
        previewAssetPath = "cards/foods/foods_easy_03.webp"
    )
    Category.CLOTHES -> CategoryVisualSpec(
        fill = Color(0xFFC084FC),
        lip = Color(0xFF9333EA),
        ink = Color.White,
        badgeFill = Color(0xFF7E22CE).copy(alpha = 0.28f),
        badgeInk = Color.White,
        icon = Icons.Rounded.Checkroom,
        previewAssetPath = "cards/clothes/clothes_easy_01.webp"
    )
    Category.FAMILY_MEMBERS -> CategoryVisualSpec(
        fill = Color(0xFF2DD4BF),
        lip = Color(0xFF0D9488),
        ink = Color(0xFF042F2E),
        badgeFill = Color(0xFF0F766E).copy(alpha = 0.16f),
        badgeInk = Color(0xFF042F2E),
        icon = Icons.Rounded.FamilyRestroom,
        previewAssetPath = "cards/family_members/family_members_easy_01.webp"
    )
    Category.VERB -> CategoryVisualSpec(
        fill = Color(0xFF818CF8),
        lip = Color(0xFF4F46E5),
        ink = Color.White,
        badgeFill = Color(0xFF4338CA).copy(alpha = 0.30f),
        badgeInk = Color.White,
        icon = Icons.AutoMirrored.Rounded.DirectionsRun,
        previewAssetPath = "cards/verb/verb_easy_01.webp"
    )
    Category.HOBBY -> CategoryVisualSpec(
        fill = Color(0xFFFBBF24),
        lip = Color(0xFFD97706),
        ink = Color(0xFF451A03),
        badgeFill = Color(0xFF92400E).copy(alpha = 0.16f),
        badgeInk = Color(0xFF451A03),
        icon = Icons.Rounded.SportsEsports,
        previewAssetPath = "cards/hobby/hobby_easy_01.webp"
    )
}

/**
 * Tactile 3D container with a chunky bottom lip that depresses with spring physics when pressed.
 */
@Composable
fun Tactile3DCard(
    faceColor: Color,
    lipColor: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    lipHeight: Dp = 5.dp,
    border: BorderStroke? = null,
    enabled: Boolean = true,
    sfx: UiSfx = UiSfx.CLICK,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val targetOffsetY = if (onClick != null && enabled && isPressed) lipHeight else 0.dp
    val offsetY by animateDpAsState(
        targetValue = targetOffsetY,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.6f),
        label = "tactileOffset"
    )
    val playSfx = LocalUiSfx.current
    val haptic = LocalHapticFeedback.current

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = {
                if (sfx != UiSfx.NONE) {
                    playSfx(sfx)
                }
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .padding(bottom = lipHeight)
            .then(clickableModifier)
    ) {
        // Bottom 3D lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = lipHeight)
                .clip(shape)
                .background(lipColor)
        )
        // Top interactive face
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = offsetY)
                .clip(shape)
                .background(faceColor)
                .then(if (border != null) Modifier.border(border, shape) else Modifier),
            content = content
        )
    }
}

/**
 * Static 3D section panel (non-clickable) for Setup / RoleSwap / Summary cards.
 */
@Composable
fun Tactile3DPanel(
    modifier: Modifier = Modifier,
    faceColor: Color = WarmWhiteSurface,
    lipColor: Color = CreamBorder,
    shape: Shape = RoundedCornerShape(24.dp),
    lipHeight: Dp = 5.dp,
    border: BorderStroke = BorderStroke(1.5.dp, lipColor),
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.padding(bottom = lipHeight)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = lipHeight)
                .clip(shape)
                .background(lipColor)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(faceColor)
                .border(border, shape),
            content = content
        )
    }
}

@Composable
fun Tactile3DButton(
    onClick: () -> Unit,
    faceColor: Color,
    lipColor: Color,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.White,
    shape: Shape = RoundedCornerShape(20.dp),
    lipHeight: Dp = 5.dp,
    enabled: Boolean = true,
    border: BorderStroke? = null,
    sfx: UiSfx = UiSfx.CLICK,
    content: @Composable RowScope.() -> Unit
) {
    val resolvedFace = if (enabled) faceColor else Color(0xFFE2E8F0)
    val resolvedLip = if (enabled) lipColor else Color(0xFFCBD5E1)
    val resolvedContent = if (enabled) contentColor else Color(0xFF94A3B8)

    Tactile3DCard(
        faceColor = resolvedFace,
        lipColor = resolvedLip,
        modifier = modifier,
        shape = shape,
        lipHeight = lipHeight,
        border = border,
        enabled = enabled,
        sfx = sfx,
        onClick = onClick
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedContent) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

@Composable
fun TactileIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    faceColor: Color = WarmWhiteSurface,
    lipColor: Color = CreamBorder,
    iconTint: Color = DeepNavyInk,
    sfx: UiSfx = UiSfx.CLICK
) {
    Tactile3DCard(
        faceColor = faceColor,
        lipColor = lipColor,
        shape = RoundedCornerShape(16.dp),
        lipHeight = 4.dp,
        border = BorderStroke(1.5.dp, lipColor),
        modifier = modifier.size(48.dp),
        sfx = sfx,
        onClick = onClick
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier
                .align(Alignment.Center)
                .size(24.dp)
        )
    }
}

@Composable
fun ClayStickerThumb(
    assetPath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 62.dp,
    cornerRadius: Dp = 18.dp,
    borderColor: Color = Color.White
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.White)
            .border(2.dp, borderColor, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = "file:///android_asset/$assetPath",
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
                .clip(RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(8.dp)))
        )
    }
}
