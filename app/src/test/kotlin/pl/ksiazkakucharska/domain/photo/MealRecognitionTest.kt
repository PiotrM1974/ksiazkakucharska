package pl.ksiazkakucharska.domain.photo

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import pl.ksiazkakucharska.data.demo.demoRecipes

class MealRecognitionTest {
    private fun response(payload: String, status: String = "completed", type: String = "output_text"): String {
        val content = JSONArray().put(JSONObject().put("type", type).put("text", payload))
        return JSONObject().put("status", status).put("output", JSONArray()
            .put(JSONObject().put("type", "reasoning"))
            .put(JSONObject().put("type", "message").put("content", content))).toString()
    }

    @Test fun requestContainsOnlyImageInstructionsAndSchemaWithoutStorage() {
        val request = MealRecognition.request("YWJj")
        assertFalse(request.getBoolean("store"))
        val format = request.getJSONObject("text").getJSONObject("format")
        assertTrue(format.getBoolean("strict"))
        assertFalse(format.getJSONObject("schema").getBoolean("additionalProperties"))
        val input = request.getJSONArray("input")
        assertEquals(1, input.length())
        val content = input.getJSONObject(0).getJSONArray("content")
        assertEquals(2, content.length())
        assertEquals("input_text", content.getJSONObject(0).getString("type"))
        assertEquals("data:image/jpeg;base64,YWJj", content.getJSONObject(1).getString("image_url"))
    }

    @Test fun parsesMessageAfterReasoningAndDeduplicatesPolishIngredients() {
        val labels = MealRecognition.parse(response("""{"dish":" Jajecznica ","ingredients":["jajka","jajo","", "masło"]}"""))
        assertEquals(FoodLabels("Jajecznica", listOf("jajka", "masło")), labels)
        val result = MealIndex(demoRecipes).suggest(labels)
        assertEquals("polish-scrambled-eggs", result.first().recipe.id)
        assertEquals(listOf("jajka", "masło"), result.first().matched)
        assertTrue(result.size <= 5 && result.all { it.recipe in demoRecipes })
    }

    @Test fun manualProductSearchAndDishOnlyBothWorkOffline() {
        val index = MealIndex(demoRecipes)
        val rows = index.suggest(FoodLabels("", listOf("jajko","maslo","szczypiorek")))
        assertEquals("polish-scrambled-eggs", rows.first().recipe.id)
        assertEquals("aglio-olio-demo", index.suggest(FoodLabels("spaghetti aglio e olio", emptyList())).first().recipe.id)
    }

    @Test fun refusesIncompleteRefusedAndInvalidLabels() {
        val json = """{"dish":"Placki","ingredients":[]}"""
        assertThrows(IllegalArgumentException::class.java) { MealRecognition.parse(response(json, "incomplete")) }
        assertThrows(IllegalArgumentException::class.java) { MealRecognition.parse(response(json, type = "refusal")) }
        assertThrows(IllegalArgumentException::class.java) { MealRecognition.parse(response("""{"dish":"","ingredients":[23]}""")) }
    }

    @Test fun nonFoodAndUnmatchedFoodsNeverYieldRandomDishes() {
        val index = MealIndex(demoRecipes)
        assertTrue(index.suggest(MealRecognition.parse(response("""{"dish":"","ingredients":[]}"""))).isEmpty())
        assertTrue(index.suggest(FoodLabels("", listOf("nieznanyprodukt"))).isEmpty())
    }
}
