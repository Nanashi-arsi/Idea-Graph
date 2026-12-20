package com.example.ideagraph.ui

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ideagraph.R
import com.example.ideagraph.viewmodel.IdeaDetailViewModel
import com.example.ideagraph.viewmodel.IdeaEditorViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun IdeaEditorScreen(id: String, onBack: () -> Unit) {
    val viewModel: IdeaEditorViewModel = koinViewModel(key = "editor-$id", parameters = { parametersOf(id) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp)) {
        TextButton(onClick = onBack) { Text("‹  " + stringResource(R.string.back)) }
        Spacer(Modifier.height(14.dp))
        Eyebrow(stringResource(R.string.ideas_eyebrow))
        Spacer(Modifier.height(10.dp))
        Text(stringResource(if (id == "new") R.string.editor_new else R.string.editor_edit), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.editor_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(30.dp))
        when {
            state.loading -> Text(stringResource(R.string.loading))
            state.missing -> Text(stringResource(if (state.error) R.string.generic_error else R.string.missing_idea))
            else -> {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = viewModel::setTitle,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.title_label)) },
                    placeholder = { Text(stringResource(R.string.title_hint)) },
                    singleLine = true,
                    isError = state.titleError,
                    supportingText = if (state.titleError) ({ Text(stringResource(R.string.title_required)) }) else null,
                    shape = RoundedCornerShape(16.dp),
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = state.body,
                    onValueChange = viewModel::setBody,
                    modifier = Modifier.fillMaxWidth().height(210.dp),
                    label = { Text(stringResource(R.string.body_label)) },
                    placeholder = { Text(stringResource(R.string.body_hint)) },
                    shape = RoundedCornerShape(16.dp),
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = state.tags,
                    onValueChange = viewModel::setTags,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.tags_label)) },
                    placeholder = { Text(stringResource(R.string.tags_hint)) },
                    supportingText = { Text(stringResource(R.string.tags_helper)) },
                    shape = RoundedCornerShape(16.dp),
                )
                if (state.error) Text(stringResource(R.string.generic_error), color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(20.dp))
                Button(onClick = { viewModel.save(onBack) }, enabled = !state.saving, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                    Text(stringResource(if (state.saving) R.string.saving else R.string.save))
                }
                TextButton(onClick = onBack, enabled = !state.saving, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
}

@Composable
fun IdeaDetailScreen(id: String, onBack: () -> Unit, onEdit: () -> Unit, onOpen: (String) -> Unit, onDeleted: () -> Unit) {
    val viewModel: IdeaDetailViewModel = koinViewModel(key = "detail-$id", parameters = { parametersOf(id) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_message)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.delete(onDeleted) }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("‹  " + stringResource(R.string.back)) }
            Row {
                TextButton(onClick = onEdit, enabled = state.idea != null && !state.busy) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = { confirmDelete = true }, enabled = state.idea != null && !state.busy) { Text(stringResource(R.string.delete)) }
            }
        }
        Spacer(Modifier.height(20.dp))
        val idea = state.idea
        if (state.loading) {
            Text(stringResource(R.string.loading))
        } else if (idea == null) {
            Text(stringResource(R.string.missing_idea))
        } else {
            Eyebrow(stringResource(R.string.nav_ideas).uppercase())
            Spacer(Modifier.height(12.dp))
            Text(idea.title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.created, formatDate(idea.createdAt.toString())) + "  ·  " + stringResource(R.string.updated, formatDate(idea.updatedAt.toString())), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (idea.tags.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                TagRow(idea.tags)
            }
            if (idea.body.isNotBlank()) {
                Spacer(Modifier.height(28.dp))
                Text(idea.body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(32.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.connections), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.connections_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            if (state.links.isEmpty()) {
                Text(stringResource(R.string.no_connections), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            state.links.forEach { link ->
                val targetId = if (link.fromIdeaId == id) link.toIdeaId else link.fromIdeaId
                val target = state.ideas.firstOrNull { it.id == targetId }
                ConnectionCard(
                    title = target?.title ?: stringResource(R.string.untitled),
                    detail = link.label,
                    action = stringResource(R.string.unlink),
                    enabled = !state.busy,
                    onAction = { viewModel.unlink(link.id) },
                    onOpen = { onOpen(targetId) },
                )
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(18.dp))
            OutlinedButton(onClick = viewModel::suggestLinks, enabled = !state.busy, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Text(stringResource(R.string.suggest_button))
            }
            if (state.error) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.generic_error), color = MaterialTheme.colorScheme.error)
            }
            if (state.suggested) {
                Spacer(Modifier.height(26.dp))
                Text(stringResource(R.string.suggestions), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                if (state.suggestions.isEmpty()) {
                    Text(stringResource(R.string.no_suggestions), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                state.suggestions.forEach { suggestion ->
                    val target = state.ideas.firstOrNull { it.id == suggestion.targetIdeaId }
                    ConnectionCard(
                        title = target?.title ?: stringResource(R.string.untitled),
                        detail = suggestion.reason + "  ·  " + stringResource(R.string.score, suggestion.score),
                        action = stringResource(R.string.link),
                        enabled = !state.busy && target != null,
                        onAction = { viewModel.link(suggestion.targetIdeaId) },
                        onOpen = { onOpen(suggestion.targetIdeaId) },
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(36.dp))
        }
    }
}

@Composable
private fun ConnectionCard(title: String, detail: String?, action: String, enabled: Boolean, onAction: () -> Unit, onOpen: () -> Unit) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                TextButton(onClick = onOpen) { Text(title, style = MaterialTheme.typography.titleSmall) }
                if (!detail.isNullOrBlank()) Text(detail, modifier = Modifier.padding(start = 12.dp, bottom = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onAction, enabled = enabled) { Text(action) }
        }
    }
}
