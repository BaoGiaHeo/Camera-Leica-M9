package com.example.camui

import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyCameraLookRecipeTest {
    private fun recipe(name: String): LegacyCameraLookRecipe =
        legacyCameraLookRecipe(
            BuiltInCameraLookPresetDefinition(
                id = "test_" + name.lowercase().replace(' ', '_'),
                name = name,
                categoryId = "test",
                categoryName = "Test"
            )
        )

    @Test
    fun majorFilmFamiliesProduceDistinctRecipes() {
        assertNotEquals(recipe("Provia"), recipe("Astia"))
        assertNotEquals(recipe("Pro Neg Std"), recipe("Pro Neg Hi"))
        assertNotEquals(recipe("Portra 400"), recipe("Kodak Gold"))
        assertNotEquals(recipe("Leica Natural"), recipe("Leica Vivid"))
    }

    @Test
    fun higherContrastProfilesAreActuallyStronger() {
        assertTrue(recipe("Pro Neg Hi").contrast > recipe("Pro Neg Std").contrast)
        assertTrue(recipe("Leica Vivid").saturation > recipe("Leica Natural").saturation)
        assertTrue(recipe("Zeiss Cool").blueShadow > recipe("Zeiss Warm").blueShadow)
    }
}
