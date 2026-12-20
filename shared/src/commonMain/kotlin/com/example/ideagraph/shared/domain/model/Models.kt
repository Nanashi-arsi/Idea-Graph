package com.example.ideagraph.shared.domain.model

import kotlinx.datetime.Instant

data class Idea(
    val id: String,
    val title: String,
    val body: String,
    val tags: List<String>,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class IdeaLink(
    val id: String,
    val fromIdeaId: String,
    val toIdeaId: String,
    val label: String?,
    val createdAt: Instant,
)

data class Tag(val id: String, val name: String)

data class IdeaSuggestion(
    val sourceIdeaId: String,
    val targetIdeaId: String,
    val score: Int,
    val reason: String,
)
