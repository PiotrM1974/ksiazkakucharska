package pl.ksiazkakucharska.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import pl.ksiazkakucharska.data.local.FavoriteEntity
import pl.ksiazkakucharska.data.local.PantryItemEntity
import pl.ksiazkakucharska.data.local.ShoppingItemEntity
import pl.ksiazkakucharska.data.local.ShoppingAdjustmentEntity
import pl.ksiazkakucharska.data.local.ShoppingOmissionEntity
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
            omissions = listOf(ShoppingOmissionEntity(recipes.last().id, "plan:MASS:maslo")),
            adjustments = listOf(ShoppingAdjustmentEntity("plan:VOLUME:mleko", recipes.last().id, "-20", "LITER")),
        )

        val decoded = CookbookBackupCodec.decode(CookbookBackupCodec.encode(recipes, userData))

        assertEquals(recipes, decoded.recipes)
        assertEquals(userData, decoded.userData)
    }

    @Test
    fun acceptsPreviousBackupWithoutAdjustmentTables() {
        val empty = UserDataBackupSnapshot(emptyList(), emptyList(), emptyList(), emptyList())
        val encoded = org.json.JSONObject(CookbookBackupCodec.encode(demoRecipes.take(1), empty))
        encoded.put("version", 1)
        encoded.remove("omissions")
        encoded.remove("adjustments")
        assertEquals(empty, CookbookBackupCodec.decode(encoded.toString()).userData)
    }

    @Test
    fun validatesBeforeMergingAndDoesNotDuplicateEquivalentRecords() {
        val recipe = demoRecipes.first().copy(isUserCreated = true)
        val stock = PantryItemEntity("m", "Masło", "maslo", "150", "GRAM", 12L)
        val snapshot = UserDataBackupSnapshot(listOf(FavoriteEntity(recipe.id, 23L)), listOf(stock), emptyList(),
            listOf(ShoppingRecipeSelectionEntity(recipe.id, 4, 0)))
        val source = DecodedCookbookBackup(listOf(recipe), snapshot)
        val empty = UserDataBackupSnapshot(emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(source, additions(source, emptyList(), empty))
        assertEquals(DecodedCookbookBackup(emptyList(), empty), additions(source, listOf(recipe), snapshot))
        assertThrows(IllegalArgumentException::class.java) {
            additions(source, listOf(recipe.copy(title = "Zmieniony tytuł")), snapshot)
        }
        assertThrows(IllegalArgumentException::class.java) {
            additions(source, listOf(recipe), snapshot.copy(pantry = listOf(stock.copy(quantity = "151"))))
        }
    }

    @Test
    fun rejectsDuplicateIdsDanglingOmissionsInvalidUnitsAndUnsafeQuantities() {
        val stock = PantryItemEntity("m", "Masło", "maslo", "150", "GRAM", 12L)
        val empty = UserDataBackupSnapshot(emptyList(), emptyList(), emptyList(), emptyList())
        for (invalid in listOf(
            empty.copy(pantry = listOf(stock, stock)),
            empty.copy(pantry = listOf(stock.copy(unit = "UNKNOWN"))),
            empty.copy(pantry = listOf(stock.copy(quantity = "1E+10000000"))),
            empty.copy(pantry = listOf(stock.copy(quantity = "-1"))),
            empty.copy(omissions = listOf(ShoppingOmissionEntity("missing", "plan:MASS:maslo"))),
        )) {
            assertThrows(IllegalArgumentException::class.java) {
                CookbookBackupCodec.decode(CookbookBackupCodec.encode(emptyList(), invalid))
            }
        }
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
