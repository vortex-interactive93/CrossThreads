package com.crossthreads.bible.data.repository

import com.crossthreads.bible.data.model.PlanCategory
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReadingPlanCatalogTest {

    @Test
    fun plansCatalogAsset_hasValidCategoriesAndUniqueIds() {
        val assetFile = File("src/main/assets/reading_plans/plans_catalog.json").let { candidate ->
            if (candidate.exists()) candidate else File("app/src/main/assets/reading_plans/plans_catalog.json")
        }
        assertTrue("plans_catalog.json should exist", assetFile.exists())

        val array = JSONArray(assetFile.readText())
        assertTrue("Catalog should not be empty", array.length() > 0)

        val seenIds = mutableSetOf<String>()
        val populatedCategories = mutableSetOf<PlanCategory>()

        for (i in 0 until array.length()) {
            val planObj = array.getJSONObject(i)
            val id = planObj.getString("id")
            val category = PlanCategory.valueOf(planObj.getString("category"))
            val totalDays = planObj.getInt("totalDays")

            assertTrue("Duplicate plan id: $id", seenIds.add(id))
            assertTrue("Plan $id must have positive totalDays", totalDays > 0)
            populatedCategories.add(category)
        }

        // Every non-ALL category filter chip shown in PlansScreen must have at least one plan
        val expectedCategories = PlanCategory.entries.filter { it != PlanCategory.ALL }.toSet()
        assertEquals(expectedCategories, populatedCategories)
    }
}
