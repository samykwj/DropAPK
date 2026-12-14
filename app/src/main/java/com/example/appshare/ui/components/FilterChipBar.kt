package com.example.appshare.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.GetApp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appshare.data.AppCategory
import com.example.appshare.utils.FadingLazyRow
import com.example.appshare.utils.PressIntensity
import com.example.appshare.utils.performOneUIFeedback
import com.example.appshare.utils.pressFeel

@Composable
fun FilterChipBar(
    selectedCategory: AppCategory,
    onCategorySelected: (AppCategory) -> Unit,
    totalCount: Int,
    userCount: Int,
    systemCount: Int,
    gamesCount: Int,
    backupsCount: Int,
    hideSystemApps: Boolean,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val categories = AppCategory.entries.filter { if (hideSystemApps) it != AppCategory.SYSTEM else true }.toTypedArray()
    val listState = rememberLazyListState()

    LaunchedEffect(selectedCategory) {
        val index = categories.indexOf(selectedCategory)
        if (index >= 0) {
            listState.animateScrollToItem(index)
        }
    }

    FadingLazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(categories) { _, category ->
            val isSelected = category == selectedCategory

            val backgroundColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                label = "ChipBackground"
            )

            val borderColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                },
                label = "ChipBorder"
            )

            val contentColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.surface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "ChipContent"
            )

            val badgeBgColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
                },
                label = "BadgeBgColor"
            )

            val badgeCount = when (category) {
                AppCategory.ALL -> totalCount
                AppCategory.USER -> userCount
                AppCategory.SYSTEM -> systemCount
                AppCategory.GAMES -> gamesCount
                AppCategory.BACKUPS -> backupsCount
                else -> null
            }

            val icon = getCategoryIcon(category)

            Surface(
                shape = CircleShape,
                color = backgroundColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .height(42.dp)
                    .clip(CircleShape)
                    .pressFeel(
                        intensity = PressIntensity.Small,
                        inScrollableList = true,
                        onClick = {
                            haptic.performOneUIFeedback()
                            onCategorySelected(category)
                        }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(backgroundColor)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = category.label,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.5.sp
                        ),
                        color = contentColor
                    )

                    if (badgeCount != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(badgeBgColor)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "$badgeCount",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = contentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun getCategoryIcon(category: AppCategory): ImageVector {
    return when (category) {
        AppCategory.ALL -> Icons.Default.Apps
        AppCategory.USER -> Icons.Default.Person
        AppCategory.SYSTEM -> Icons.Default.Android
        AppCategory.GAMES -> Icons.Default.Games
        AppCategory.SOCIAL -> Icons.Default.Share
        AppCategory.TOOLS -> Icons.Default.Build
        AppCategory.PRODUCTIVITY -> Icons.Default.Work
        AppCategory.MEDIA -> Icons.Default.PlayCircle
        AppCategory.OTHER -> Icons.Default.Folder
        AppCategory.BACKUPS -> Icons.Default.GetApp
    }
}
