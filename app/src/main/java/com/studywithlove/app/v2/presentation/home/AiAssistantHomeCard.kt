package com.studywithlove.app.v2.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studywithlove.app.v2.R

@Composable
fun AiAssistantHomeCard() {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.primaryContainer.copy(alpha = 0.82f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 104.dp)
                .background(colors.primary.copy(alpha = 0.035f))
        ) {
            Column(
                modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth(0.64f)
                    .padding(start = 14.dp, top = 9.dp, bottom = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("ТВОЙ AI-ПАРТНЁР", color = colors.primary,
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp)
                Text("ИИ-помощник", color = colors.onPrimaryContainer,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Объяснит сложное и поможет разобраться в заданиях",
                    color = colors.onPrimaryContainer.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.bodySmall, maxLines = 3,
                    overflow = TextOverflow.Ellipsis)
            }
            Image(
                painter = painterResource(R.drawable.ai_assistant),
                contentDescription = "Виртуальный ИИ-помощник",
                contentScale = ContentScale.Crop,
                modifier = Modifier.align(Alignment.BottomEnd).size(width = 100.dp, height = 104.dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, bottomEnd = 24.dp))
            )
        }
    }
}
