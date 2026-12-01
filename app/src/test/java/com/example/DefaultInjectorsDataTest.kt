package com.example

import com.example.data.DefaultInjectorsData
import com.example.data.DefaultTuningData
import com.example.model.ComponentCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultInjectorsDataTest {

  @Test
  fun `default component ids are unique`() {
    val ids = DefaultTuningData.getInitialComponents().map { it.id }
    assertEquals(ids.size, ids.toSet().size)
  }

  @Test
  fun `every added injector has dead time, flow and source`() {
    val injectors = DefaultInjectorsData.getComponents()
    assertEquals(7, injectors.size)
    for (inj in injectors) {
      assertEquals(ComponentCategory.INJECTORS, inj.category)
      assertTrue("${inj.id}: brak tabel dead time", inj.deadTimeTables.isNotEmpty())
      inj.deadTimeTables.forEach { t ->
        assertTrue("${inj.id}: pusta tabela", t.points.isNotEmpty())
        t.points.forEach { p -> assertNotNull("${inj.id}: zły czas ${p.timeMs}", p.timeMs.toDoubleOrNull()) }
      }
      assertNotNull(inj.flowRateCc)
      assertTrue("${inj.id}: brak źródła", inj.importantNotes.contains("Źródło"))
    }
  }

  @Test
  fun `deatschwerks tables have four pressures and drop with voltage`() {
    DefaultInjectorsData.getComponents().filter { it.id.startsWith("dw_") && it.id != "dw_42m_1800" }.forEach { inj ->
      assertEquals(4, inj.deadTimeTables.size)
      inj.deadTimeTables.forEach { t ->
        val times = t.points.map { it.timeMs.toDouble() }
        assertEquals(times.sortedDescending(), times)
      }
    }
  }
}
