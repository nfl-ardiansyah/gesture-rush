package com.nopalarip.gesturerush.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Toys
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.ui.SetupFormState

private data class CategoryVisual(
    val icon: ImageVector,
    val accent: Color
)

private fun Category.visual(): CategoryVisual = when (this) {
    Category.HEALTH_AND_MEDICINE -> CategoryVisual(Icons.Rounded.LocalHospital, Color(0xFFEF4444))
    Category.JOB -> CategoryVisual(Icons.Rounded.Work, Color(0xFF3B82F6))
    Category.TRANSPORTATION -> CategoryVisual(Icons.Rounded.DirectionsCar, Color(0xFF0EA5E9))
    Category.ANIMAL -> CategoryVisual(Icons.Rounded.Pets, Color(0xFF10B981))
    Category.SPORT_AND_EQUIPMENT -> CategoryVisual(Icons.Rounded.SportsSoccer, Color(0xFFF97316))
    Category.CRIME_AND_CRIMINALS -> CategoryVisual(Icons.Rounded.Gavel, Color(0xFF64748B))
    Category.NUMBERS -> CategoryVisual(Icons.Rounded.Pin, Color(0xFF8B5CF6))
    Category.COLORS -> CategoryVisual(Icons.Rounded.Palette, Color(0xFFEC4899))
    Category.ALPHABET -> CategoryVisual(Icons.Rounded.Abc, Color(0xFF6366F1))
    Category.SEASON_AND_WEATHER -> CategoryVisual(Icons.Rounded.WbSunny, Color(0xFFF59E0B))
    Category.BODY_PARTS -> CategoryVisual(Icons.Rounded.AccessibilityNew, Color(0xFF14B8A6))
    Category.TOYS -> CategoryVisual(Icons.Rounded.Toys, Color(0xFFE11D48))
    Category.OBJECTS_IN_SCHOOL -> CategoryVisual(Icons.Rounded.School, Color(0xFF2563EB))
    Category.PLACES -> CategoryVisual(Icons.Rounded.Place, Color(0xFF059669))
    Category.FOODS -> CategoryVisual(Icons.Rounded.Restaurant, Color(0xFFEA580C))
    Category.CLOTHES -> CategoryVisual(Icons.Rounded.Checkroom, Color(0xFFA855F7))
    Category.FAMILY_MEMBERS -> CategoryVisual(Icons.Rounded.FamilyRestroom, Color(0xFF0D9488))
    Category.VERB -> CategoryVisual(Icons.AutoMirrored.Rounded.DirectionsRun, Color(0xFF4F46E5))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPickerScreen(
    form: SetupFormState,
    isMuted: Boolean,
    onMixModeChange: (Boolean) -> Unit,
    onCategoryClick: (Category) -> Unit,
    onContinueMix: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenCredits: () -> Unit
) {
    val mixReady = form.isMixMode && form.selectedCategories.size == 2

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Gesture Rush", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Pick a Category",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleMute) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "Unmute sound effects" else "Mute sound effects"
                        )
                    }
                    IconButton(onClick = onOpenCredits) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Asset credits and licenses"
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (form.isMixMode) {
                Surface(tonalElevation = 3.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = onContinueMix,
                            enabled = mixReady,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Text(
                                text = if (mixReady) {
                                    "Continue (${form.selectedCategories[0].displayName} + ${form.selectedCategories[1].displayName})"
                                } else {
                                    "Select 2 Categories (${form.selectedCategories.size}/2)"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (mixReady) {
                                Spacer(Modifier.padding(horizontal = 4.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !form.isMixMode,
                        onClick = { onMixModeChange(false) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) {
                        Text("Regular Mode")
                    }
                    SegmentedButton(
                        selected = form.isMixMode,
                        onClick = { onMixModeChange(true) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) {
                        Text("Mix Mode (2)")
                    }
                }
                Text(
                    text = if (form.isMixMode) {
                        "Pick 2 categories to shuffle into one deck (${form.selectedCategories.size}/2 selected)."
                    } else {
                        "Tap any category card to set up your match."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(Category.entries, key = { it.name }) { category ->
                    val selectedIndex = form.selectedCategories.indexOf(category)
                    val isSelected = selectedIndex >= 0
                    CategoryGridCard(
                        category = category,
                        isSelected = isSelected,
                        showSelectionBadge = form.isMixMode && isSelected,
                        onClick = { onCategoryClick(category) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryGridCard(
    category: Category,
    isSelected: Boolean,
    showSelectionBadge: Boolean,
    onClick: () -> Unit
) {
    val visual = category.visual()
    val containerColor = if (isSelected) {
        visual.accent.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val borderColor = if (isSelected) {
        visual.accent
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }

    OutlinedCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = containerColor),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .height(116.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            if (showSelectionBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(visual.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(visual.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
