package com.studywithlove.app.v2.presentation.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.studywithlove.app.v2.domain.study.StudyModule

@Composable
fun QuickAccessTile(
    module: StudyModule,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val (icon, tint) = when (module) {
        StudyModule.QUIZ -> Icons.Rounded.EmojiEvents to colors.primary
        StudyModule.PLANNER -> Icons.Rounded.CalendarMonth to colors.secondary
        StudyModule.ACHIEVEMENTS -> Icons.Rounded.EmojiEvents to colors.primary
        StudyModule.PROGRESS -> Icons.Rounded.TrendingUp to colors.primary
        StudyModule.ATMOSPHERE -> Icons.Rounded.Headphones to colors.secondary
        StudyModule.STUDY -> Icons.Rounded.AutoStories to colors.primary
        StudyModule.EXAM -> Icons.Rounded.CalendarMonth to colors.secondary
    }
    Card(
        modifier = modifier.heightIn(min = 100.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp).padding(start = 14.dp, end = 11.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    module.title,
                    color = colors.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                                    )
                Spacer(Modifier.height(4.dp))
                Text(
                    module.shortDescription,
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 3
                )
            }
            Spacer(Modifier.width(7.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tint.copy(alpha = 0.11f)
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = module.title,
                        tint = tint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}
