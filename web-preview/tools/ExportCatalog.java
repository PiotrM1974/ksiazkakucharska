import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import pl.ksiazkakucharska.domain.catalog.Recipe;
import pl.ksiazkakucharska.domain.nutrition.CalorieEstimatorKt;

/** Exports the actual compiled Android demo catalog for the static web preview. */
public final class ExportCatalog {
    private static Object get(Object target, String method) throws Exception {
        return target.getClass().getMethod(method).invoke(target);
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return result;
    }

    private static String label(Object value) throws Exception { return (String) get(value, "getLabel"); }

    private static Object source(Object value) throws Exception {
        if (value == null) return null;
        return map("title", get(value, "getTitle"), "url", get(value, "getUrl"),
                "publisher", get(value, "getPublisher"), "accessDate", get(value, "getAccessDate"),
                "verificationNote", get(value, "getVerificationNote"), "usageNote", get(value, "getUsageNote"));
    }

    private static List<Object> enumLabels(Iterable<?> values) throws Exception {
        List<Object> result = new ArrayList<>();
        for (Object value : values) result.add(label(value));
        return result;
    }

    private static Object recipe(Recipe r) throws Exception {
        List<Object> ingredients = new ArrayList<>();
        for (Object i : r.getIngredients()) {
            Object quantity = get(i, "getQuantity");
            ingredients.add(map("name", get(i, "getName"), "quantity", quantity == null ? null : quantity.toString(),
                    "unit", label(get(i, "getUnit")), "preparation", get(i, "getPreparation"), "optional", get(i, "getOptional")));
        }
        List<Object> variants = new ArrayList<>();
        for (Object v : r.getPreparationVariants()) {
            List<Object> settings = new ArrayList<>();
            for (Object s : (Iterable<?>) get(v, "getSettings"))
                settings.add(map("name", get(s, "getName"), "value", get(s, "getValue")));
            List<Object> steps = new ArrayList<>();
            for (Object s : (Iterable<?>) get(v, "getSteps"))
                steps.add(map("order", get(s, "getOrder"), "instruction", get(s, "getInstruction"),
                        "durationMinutes", get(s, "getDurationMinutes"), "temperatureCelsius", get(s, "getTemperatureCelsius"),
                        "tip", get(s, "getTip")));
            variants.add(map("id", get(v, "getId"), "device", label(get(v, "getDevice")),
                    "title", get(v, "getTitle"), "totalMinutes", get(v, "getTotalMinutes"),
                    "minimumMinutes", get(v, "getMinimumMinutes"), "maximumMinutes", get(v, "getMaximumMinutes"),
                    "temperatureCelsius", get(v, "getTemperatureCelsius"), "deviceModel", get(v, "getDeviceModel"),
                    "verification", label(get(v, "getVerification")), "settings", settings,
                    "steps", steps, "source", source(get(v, "getSource"))));
        }
        List<Object> sources = new ArrayList<>();
        for (Object s : r.getSources()) sources.add(source(s));
        List<Object> media = new ArrayList<>();
        for (Object m : r.getMediaSources()) media.add(map("id", get(m, "getId"), "title", get(m, "getTitle"),
                "localPath", get(m, "getLocalPath"), "url", get(m, "getUrl"), "publisher", get(m, "getPublisher"),
                "license", get(m, "getLicense"), "permissionStatus", label(get(m, "getPermissionStatus")),
                "usageNote", get(m, "getUsageNote"), "accessDate", get(m, "getAccessDate")));
        Object estimate = CalorieEstimatorKt.estimateCalories(r, Map.of());
        return map("id", r.getId(), "title", r.getTitle(), "description", r.getDescription(),
                "category", label(r.getCategory()), "cuisines", enumLabels(r.getCuisines()),
                "servings", r.getServings(), "preparationMinutes", r.getPreparationMinutes(),
                "cookingMinutes", r.getCookingMinutes(), "ingredients", ingredients,
                "preparationVariants", variants, "sources", sources, "mediaSources", media,
                "totalKcal", get(estimate, "getTotalKcal"), "kcalPerServing", get(estimate, "getKcalPerServing"),
                "includedIngredients", get(estimate, "getIncludedIngredients"),
                "omittedIngredients", get(estimate, "getOmittedIngredients"), "isUserCreated", r.isUserCreated());
    }

    private static String json(Object value) {
        if (value == null) return "null";
        if (value instanceof String s) {
            StringBuilder out = new StringBuilder("\"");
            for (char c : s.toCharArray()) {
                switch (c) {
                    case '"' -> out.append("\\\""); case '\\' -> out.append("\\\\");
                    case '\n' -> out.append("\\n"); case '\r' -> out.append("\\r"); case '\t' -> out.append("\\t");
                    default -> { if (c < 0x20) out.append(String.format("\\u%04x", (int)c)); else out.append(c); }
                }
            }
            return out.append('"').toString();
        }
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        if (value instanceof BigDecimal d) return d.toPlainString();
        if (value instanceof Map<?, ?> m) {
            List<String> entries = new ArrayList<>();
            for (var entry : m.entrySet()) entries.add(json(entry.getKey()) + ":" + json(entry.getValue()));
            return "{" + String.join(",", entries) + "}";
        }
        if (value instanceof Iterable<?> values) {
            List<String> entries = new ArrayList<>(); for (Object item : values) entries.add(json(item));
            return "[" + String.join(",", entries) + "]";
        }
        return json(value.toString());
    }

    public static void main(String[] args) throws Exception {
        @SuppressWarnings("unchecked")
        List<Recipe> recipes = (List<Recipe>) Class.forName("pl.ksiazkakucharska.data.demo.DemoRecipeCatalogKt")
                .getMethod("getDemoRecipes").invoke(null);
        List<Object> exported = new ArrayList<>();
        for (Recipe r : recipes) exported.add(recipe(r));
        Path destination = Path.of(args.length == 0 ? "web-preview/data/recipes.json" : args[0]);
        Files.createDirectories(destination.getParent());
        String catalog = json(exported);
        Files.writeString(destination, catalog, StandardCharsets.UTF_8);
        Files.writeString(Path.of("web-preview/data/recipes.js"), "window.COOKBOOK_RECIPES=" + catalog + ";", StandardCharsets.UTF_8);
        System.out.println("Exported " + recipes.size() + " recipes to " + destination.toAbsolutePath());
    }
}
