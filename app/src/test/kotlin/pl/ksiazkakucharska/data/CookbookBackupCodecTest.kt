package pl.ksiazkakucharska.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import pl.ksiazkakucharska.data.local.FavoriteEntity
import pl.ksiazkakucharska.data.local.PantryItemEntity
import pl.ksiazkakucharska.data.local.ShoppingItemEntity
import pl.ksiazkakucharska.data.local.ShoppingRecipeSelectionEntity
import pl.ksiazkakucharska.data.demo.demoRecipes

class CookbookBackupCodecTest {
    @Test
    fun roundTripsRecipesAndAllUserDataIncludingNullQuantities() {
        val recipes = demoRecipes.take(2)
        val userData = UserDataBackupSnapshot(
            favorites = listOf(FavoriteEntity(recipes.first().id, 1234L)),
            pantry = listOf(PantryItemEntity("p1", "Mąka", "mąka", null, "GRAM", 5678L)),
            shopping = listOf(ShoppingItemEntity("s1", "Sól", "sól", "2", "GRAM", true, false, true, "RECIPE", 3)),
            selectedRecipes = listOf(ShoppingRecipeSelectionEntity(recipes.last().id, 4, 2)),
        )

        val decoded = CookbookBackupCodec.decode(CookbookBackupCodec.encode(recipes, userData))

        assertEquals(recipes, decoded.recipes)
        assertEquals(userData, decoded.userData)
    }

    @Test
    fun rejectsUnsupportedVersionAndDanglingFavorite() {
        assertThrows(IllegalArgumentException::class.java) {
            CookbookBackupCodec.decode("""{"format":"ksiazkakucharska-backup","version":99,"recipes":[]}""")
        }
        val danglingFavorite = """{"format":"ksiazkakucharska-backup","version":1,"recipes":[],"favorites":[{"recipeId":"missing"}]}"""
        assertThrows(IllegalArgumentException::class.java) { CookbookBackupCodec.decode(danglingFavorite) }
    }
}
