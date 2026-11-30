package com.example.model

import androidx.compose.runtime.Immutable

/**
 * Projekt auta użytkownika: nazwa pojazdu i części z bazy, które w nim siedzą,
 * pogrupowane według kategorii (tych samych co zakładki na liście głównej).
 * Części są zapisane po identyfikatorach dokumentów z kolekcji `sensors`.
 */
@Immutable
data class CarProject(
  val id: String,
  val name: String,
  val parts: Map<ComponentCategory, List<String>> = emptyMap(),
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis()
) {
  val partsCount: Int
    get() = parts.values.sumOf { it.size }

  fun partsIn(category: ComponentCategory): List<String> = parts[category].orEmpty()
}
