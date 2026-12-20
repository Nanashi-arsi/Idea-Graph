package com.example.ideagraph.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ideagraph.R
import com.example.ideagraph.shared.domain.model.Idea
import com.example.ideagraph.shared.domain.model.IdeaLink
import com.example.ideagraph.viewmodel.GraphViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun GraphScreen(onOpen: (String) -> Unit, viewModel: GraphViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp)) {
        Eyebrow(stringResource(R.string.graph_eyebrow))
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.graph_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.graph_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        if (state.ideas.isEmpty()) {
            EmptyState(stringResource(R.string.graph_empty_title), stringResource(R.string.graph_empty_hint), Modifier.height(300.dp))
        } else {
            Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))) {
                Text(stringResource(R.string.graph_hint), modifier = Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IdeaGraphCanvas(state.ideas, state.links, onOpen)
            }
            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.graph_ideas), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            state.ideas.forEach { idea ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpen(idea.id) }.padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(idea.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                    Text("↗", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun IdeaGraphCanvas(ideas: List<Idea>, links: List<IdeaLink>, onOpen: (String) -> Unit) {
    val density = LocalDensity.current
    val rowHeight = with(density) { 116.dp.toPx() }
    val nodeRadius = with(density) { 20.dp.toPx() }
    val textSize = with(density) { 11.dp.toPx() }
    val nodeColor = MaterialTheme.colorScheme.primary
    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val graphHeight = (maxOf(3, (ideas.size + 2) / 3) * 116).dp
    Canvas(
        modifier = Modifier.fillMaxWidth().height(graphHeight).pointerInput(ideas, nodeRadius, rowHeight) {
            detectTapGestures { tap ->
                val positions = graphPositions(ideas, size.width.toFloat(), rowHeight)
                ideas.firstOrNull { idea ->
                    val position = positions.getValue(idea.id)
                    (tap - position).getDistance() <= nodeRadius * 1.5f
                }?.let { onOpen(it.id) }
            }
        },
    ) {
        val positions = graphPositions(ideas, size.width, rowHeight)
        links.forEach { link ->
            val from = positions[link.fromIdeaId]
            val to = positions[link.toIdeaId]
            if (from != null && to != null) drawLine(lineColor, from, to, strokeWidth = 2.dp.toPx())
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
        }
        ideas.forEachIndexed { index, idea ->
            val center = positions.getValue(idea.id)
            drawCircle(nodeColor.copy(alpha = 0.14f), radius = nodeRadius * 1.5f, center = center)
            drawCircle(nodeColor.copy(alpha = if (index % 2 == 0) 1f else 0.7f), radius = nodeRadius, center = center)
            val label = if (idea.title.length > 16) idea.title.take(15) + "…" else idea.title
            drawIntoCanvas { it.nativeCanvas.drawText(label, center.x, center.y + nodeRadius + textSize * 1.8f, paint) }
        }
    }
}

private fun graphPositions(ideas: List<Idea>, width: Float, rowHeight: Float): Map<String, Offset> =
    ideas.mapIndexed { index, idea ->
        idea.id to Offset(width * ((index % 3) + 0.5f) / 3f, rowHeight * (index / 3 + 0.5f))
    }.toMap()
