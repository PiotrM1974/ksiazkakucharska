import java.nio.file.*;
import java.util.*;
import java.math.BigDecimal;
import org.json.*;
import pl.ksiazkakucharska.data.demo.*;
import pl.ksiazkakucharska.domain.catalog.*;
import pl.ksiazkakucharska.domain.nutrition.CalorieEstimatorKt;

class CatalogParity {
  public static void main(String[] args) throws Exception {
    var parse = StagedRecipeCatalogKt.class.getDeclaredMethod("toRecipe", JSONObject.class);
    parse.setAccessible(true);
    var recipes = new ArrayList<>(DemoRecipeCatalogKt.getDemoRecipes());
    var staged = new JSONObject(Files.readString(Path.of("app/src/main/assets/staged-recipes.json")));
    for (var row : staged.getJSONArray("recipes")) recipes.add((Recipe) parse.invoke(null,row));
    var all = new JSONObject();
    for(var r : recipes) {
      var kcal = CalorieEstimatorKt.estimateCalories(r, Map.of()).getKcalPerServing();
      var changed = new ArrayList<>(r.getIngredients());
      var first = changed.getFirst();
      var mass = new BigDecimal("125");
      if (first.getUnit()==IngredientUnit.PIECE && first.getQuantity()!=null) mass=mass.multiply(first.getQuantity());
      changed.set(0,new RecipeIngredient(first.getName(),mass,IngredientUnit.GRAM,first.getPreparation(),first.getOptional()));
      var adjusted = new Recipe(r.getId(),r.getTitle(),r.getDescription(),r.getCategory(),r.getCuisines(),r.getServings(),
        r.getPreparationMinutes(),r.getCookingMinutes(),changed,r.getPreparationVariants(),r.getNotes(),r.getSources(),
        r.getMediaSources(),r.isUserCreated(),r.getSourceKcalPerServing(),r.getCalorieBasis());
      all.put(r.getId(),new JSONObject()
        .put("category",r.getCategory().getLabel())
        .put("minutes",r.getPreparationMinutes()+r.getCookingMinutes())
        .put("timers",r.getPreparationVariants().stream().flatMap(v->v.getSteps().stream()).map(s->s.getDurationMinutes()==null?0:s.getDurationMinutes()).toList())
        .put("kcal",kcal==null?r.getSourceKcalPerServing():kcal)
        .put("adjusted",CalorieEstimatorKt.estimateCalories(adjusted,Map.of()).getKcalPerServing())
        .put("units",r.getIngredients().stream().map(i->i.getUnit().getLabel()).toList()));
    }
    Files.writeString(Path.of("build/catalog-parity.json"),all.toString());
  }
}
