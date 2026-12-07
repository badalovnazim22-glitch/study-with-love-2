package com.studywithlove.app.v2.presentation.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

@Composable
fun CompactBottomBar(
    modifier: Modifier = Modifier,
    selectedDestination: String?,
    onDestinationSelected: (String) -> Unit
) {
    // Scaffold reserves the navigation area so page content cannot be obscured.
    Box(
        modifier = modifier
            .fillMaxWidth()
            // Keep the area around the floating pill transparent; only the pill
            // Surface below paints a background.
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 8.dp, bottom = 18.dp)
                .height(64.dp),
            shape = RoundedCornerShape(36.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 14.dp,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
            )
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactNavigationItem("home", Icons.Rounded.Home, "Главная", selectedDestination, onDestinationSelected)
                CompactNavigationItem("STUDY", Icons.Rounded.MenuBook, "Уроки", selectedDestination, onDestinationSelected)
                CompactNavigationItem("QUIZ", Icons.Rounded.Quiz, "Викторина", selectedDestination, onDestinationSelected)
                CompactNavigationItem("EXAM", Icons.Rounded.School, "Мой экзамен", selectedDestination, onDestinationSelected)
                CompactNavigationItem("TIMER", Icons.Rounded.Timer, "Таймер", selectedDestination, onDestinationSelected)
            }
        }
    }
}
@Composable
private fun RowScope.CompactNavigationItem(
    destination: String,
    icon: ImageVector,
    description: String,
    selectedDestination: String?,
    onDestinationSelected: (String) -> Unit
) {
    val selected = selectedDestination == destination
    val tint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "navigation-icon-tint"
    )
    val interaction = remember(destination) { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val indicatorScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else if (selected) 1.04f else 0.94f,
        animationSpec = tween(150),
        label = "navigation-indicator-scale"
    )
    Column(
        modifier = Modifier.weight(1f).fillMaxHeight()
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab
            ) { onDestinationSelected(destination) }
            .padding(horizontal = 1.dp, vertical = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .scale(indicatorScale)
                .background(
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                    else androidx.compose.ui.graphics.Color.Transparent,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = tint,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}
