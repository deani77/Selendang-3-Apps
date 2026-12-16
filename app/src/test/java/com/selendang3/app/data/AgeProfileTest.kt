package com.selendang3.app.data

import org.junit.Assert.*
import org.junit.Test

class AgeProfileTest {
    private fun data(ages: List<Int>): EstatePackage = EstatePackage(1, "Fictional test", "2026-10-21T00:00:00Z", listOf(
        EstateTable("fields", listOf("Field code", "Area (ha)"), ages.indices.map { listOf("DEMO$it", "1.0") }),
        EstateTable("ages", listOf("Field / category", "Age / years"), ages.mapIndexed { i, age -> listOf("DEMO$i", "$age years") }),
    ), "")

    @Test fun categoryBoundariesUseNewRanges() {
        val profile = estateAgeProfile(data(listOf(0, 3, 4, 8, 9, 15, 16, 20, 21, 24)))!!
        assertEquals(listOf(2.0, 2.0, 2.0, 2.0, 2.0), profile.bands.map { it.area })
        assertEquals(listOf("Immature\n0–3 years", "Young Mature\n4–8 years", "Early Prime\n9–15 years", "Late Prime\n16–20 years", "Old\n≥21 years"),
            profile.bands.map { it.label })
        assertEquals(10.0, profile.totalArea, 0.0001)
    }
    @Test fun incompleteOrNegativeAgeDoesNotShowFalseZeroShares() {
        assertNull(estateAgeProfile(null))
        assertNull(estateAgeProfile(data(listOf(-1))))
        val missing = data(listOf(7)).let { it.copy(tables = it.tables.map { t -> if (t.id == "ages") t.copy(rows = emptyList()) else t }) }
        assertNull(estateAgeProfile(missing))
    }
    @Test fun percentagesUseHectaresRatherThanFieldCounts() {
        val initial = data(listOf(3, 4))
        val weighted = initial.copy(tables = initial.tables.map { t ->
            if (t.id == "fields") t.copy(rows = listOf(listOf("DEMO0", "1.0"), listOf("DEMO1", "3.0"))) else t
        })
        val profile = estateAgeProfile(weighted)!!
        assertEquals(25.0, profile.bands.first().area / profile.totalArea * 100, 0.0001)
    }
}
