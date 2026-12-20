package com.example.ideagraph.shared.domain.usecase

import com.example.ideagraph.shared.domain.model.Idea
import com.example.ideagraph.shared.domain.model.IdeaSuggestion
import com.example.ideagraph.shared.domain.repository.IdeaRepository
import com.example.ideagraph.shared.domain.repository.LinkRepository
import kotlinx.coroutines.flow.first

class SuggestLinksUseCase(
    private val ideas: IdeaRepository,
    private val links: LinkRepository,
) {
    suspend operator fun invoke(sourceIdeaId: String, limit: Int = 5): List<IdeaSuggestion> {
        require(limit >= 0) { "limit must be non-negative" }
        val source = ideas.get(sourceIdeaId) ?: return emptyList()
        val linkedIds = links.listForIdea(sourceIdeaId).first().flatMap {
            listOf(it.fromIdeaId, it.toIdeaId)
        }.toSet()
        val sourceTags = source.tags.normalizedTags()
        val sourceKeywords = source.keywords()

        return ideas.list().first().asSequence()
            .filter { it.id != sourceIdeaId && it.id !in linkedIds }
            .mapNotNull { target ->
                val tags = (sourceTags intersect target.tags.normalizedTags()).sorted()
                val keywords = (sourceKeywords intersect target.keywords()).sorted()
                val score = tags.size * 3 + keywords.size
                if (score == 0) null else {
                    val reasons = buildList {
                        if (tags.isNotEmpty()) add("${tags.size} shared tags: ${tags.joinToString(", ")}")
                        if (keywords.isNotEmpty()) add("${keywords.size} shared keywords: ${keywords.joinToString(", ")}")
                    }
                    IdeaSuggestion(sourceIdeaId, target.id, score, reasons.joinToString("; "))
                }
            }
            .sortedWith(compareByDescending<IdeaSuggestion> { it.score }.thenBy { it.targetIdeaId })
            .take(limit)
            .toList()
    }
}

private fun List<String>.normalizedTags(): Set<String> =
    map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()

private fun Idea.keywords(): Set<String> =
    (title + " " + body).lowercase().split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.length >= 3 }.toSet()
