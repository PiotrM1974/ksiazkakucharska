// Run from the project root after generating the debug Room sources.
const { readFileSync } = require("node:fs");
const { DatabaseSync } = require("node:sqlite");
const assert = require("node:assert/strict");
const { test } = require("node:test");
const schema = version => JSON.parse(readFileSync(
  "app/schemas/pl.ksiazkakucharska.data.local.CookbookDatabase/" + version + ".json", "utf8"
)).database.entities;
const generated = file => readFileSync(
  "app/build/generated/source/kapt/debug/pl/ksiazkakucharska/data/local/" + file + "_Impl.java", "utf8"
);
const update = table => [generated("RecipeDao"), generated("UserDataDao")].join("\n")
  .match(new RegExp('return "(UPDATE `' + table + '` [^"]+)"'))[1];
const sql = source => [...source.matchAll(/SQLite\.execSQL\(connection, "([^"]+)"\)/g)].map(m => m[1]);

for (const [prefix, size] of [["pl50-", 50], ["pl80-", 80], ["ua30-", 30], ["pla20-", 20]])
test(`Room • dodanie ${size} dań dwa razy zachowuje jeden wpis na danie, ulubione i plan zakupów`, () => {
  const db = new DatabaseSync(":memory:");
  try {
    db.exec("PRAGMA foreign_keys = ON");
    for (const entity of schema(5)) {
      db.exec(entity.createSql.replaceAll('${TABLE_NAME}', entity.tableName));
    }
    const insert = db.prepare(generated("RecipeDao").match(/return "(INSERT INTO `recipes` [^"]+)"/)[1]);
    const change = db.prepare(update("recipes"));
    const all = [...require("../../../web-preview/data/recipes.json"),
      ...require("../main/assets/staged-recipes.json").recipes];
    const old = all.filter(r => !r.id.startsWith(prefix));
    const applyCatalog = list => {
      db.exec("BEGIN");
      const personal = new Set(db.prepare("SELECT id FROM recipes WHERE isUserCreated = 1").all().map(row => row.id));
      for (const { id, title } of list) {
        if (personal.has(id)) continue;
        const row = [id, title, "", "MAIN", 4, 25, 10, "", 0, null, null];
        try { insert.run(...row); } catch (error) {
          if (!error.message.includes("UNIQUE constraint failed: recipes.id")) throw error;
          assert.equal(change.run(...row, id).changes, 1);
        }
      }
      db.exec("COMMIT");
    };
    applyCatalog(old);
    const id = old[0].id;
    db.prepare("INSERT INTO favorites VALUES (?, 1)").run(id);
    db.prepare("INSERT INTO shopping_recipe_selections VALUES (?, 4, 0)").run(id);
    insert.run("user-local", old[0].title, "", "MAIN", 1, 0, 0, "", 1, null, null);
    db.exec("INSERT INTO preparation_variants VALUES ('v-own','user-local','POT','Garnek',10,NULL,NULL,NULL,NULL,NULL,'UNVERIFIED')");
    db.exec("INSERT INTO preparation_steps VALUES ('v-own',1,'Gotuj',10,NULL,NULL)");
    db.exec("INSERT INTO pantry_items VALUES ('p','Mak','mak','50','GRAM',123)");
    db.exec("INSERT INTO shopping_items VALUES ('m1','Sól','sol','2','GRAM',1,1,1,'Ręcznie',0)");
    db.exec("INSERT INTO shopping_items VALUES ('plan:MASS:mak','Mak','mak','65','GRAM',1,0,1,'Plan',1)");
    db.prepare("INSERT INTO shopping_omissions VALUES (?, 'plan:MASS:sol')").run(id);
    db.prepare("INSERT INTO shopping_adjustments VALUES ('plan:MASS:mak', ?, '5', 'GRAM')").run(id);
    const snapshot = () => [
      ...["favorites", "shopping_recipe_selections", "shopping_items", "shopping_omissions", "shopping_adjustments",
        "pantry_items", "preparation_variants", "preparation_steps"].map(t => db.prepare("SELECT * FROM " + t).all()),
      db.prepare("SELECT * FROM recipes WHERE isUserCreated = 1").all()
    ];
    const saved = snapshot();
    assert.equal(all.length - old.length, size);
    for (let pass = 0; pass < 2; pass++) {
      applyCatalog([...all, {id:"user-local", title:"Kolizja z katalogiem"}]);
      assert.deepEqual(snapshot(), saved);
      assert.equal(db.prepare("SELECT COUNT(*) AS n FROM recipes").get().n, all.length + 1);
      assert.equal(db.prepare("SELECT COUNT(DISTINCT title) AS n FROM recipes WHERE isUserCreated = 0").get().n, all.length);
      assert.equal(db.prepare("SELECT id FROM recipes WHERE isUserCreated = 1").get().id, "user-local");
      assert.equal(db.prepare("SELECT recipeId FROM favorites").get().recipeId, id);
      assert.equal(db.prepare("SELECT recipeId FROM shopping_recipe_selections").get().recipeId, id);
    }
  } finally { db.close(); }
});

test("Synchronizacja nie przelicza zakupów i sprawdza dane przed zatwierdzeniem", () => {
  const repository = readFileSync("app/src/main/java/pl/ksiazkakucharska/data/RecipeRepository.kt","utf8");
  const sync = repository.slice(repository.indexOf("private suspend fun synchronizeBuiltIns"),repository.indexOf("suspend fun save("));
  assert.doesNotMatch(sync, /refreshShopping|clearShopping|deleteRecipe/);
  assert.match(sync, /database\.withTransaction[\s\S]*backupSnapshot\(\)[\s\S]*writeRecipes\(bundled\.filterNot[\s\S]*check\(before == userData\.backupSnapshot\(\)\)/);
  assert.match(sync, /check\(ownRecipes ==/);
  const database = readFileSync("app/src/main/java/pl/ksiazkakucharska/data/local/CookbookDatabase.kt", "utf8");
  assert.doesNotMatch(database, /fallbackToDestructiveMigration|deleteDatabase/);
});

test("Room v4→5 retains recipes, favorites and shopping, rolls back a late failure and cascades only on removal", () => {
  const db = new DatabaseSync(":memory:");
  try {
    db.exec("PRAGMA foreign_keys = ON");
    for (const entity of schema(4)) {
      for (const row of [entity, ...(entity.indices || [])]) {
        db.exec(row.createSql.replaceAll('${TABLE_NAME}', entity.tableName));
      }
    }
    const original = ["r1", "Pierogi", "Przepis", "MAIN", 4, 25, 10, "", 1, null, null];
    db.prepare("INSERT INTO recipes VALUES (?,?,?,?,?,?,?,?,?,?,?)").run(...original);
    db.exec("INSERT INTO favorites VALUES ('r1',10); INSERT INTO shopping_recipe_selections VALUES ('r1',3,0)");
    db.exec("INSERT INTO shopping_items VALUES ('m1','Sól','sol','2','GRAM',1,1,0,'Ręcznie',0)");
    db.exec("INSERT INTO preparation_variants VALUES ('v1','r1','POT','Garnek',10,NULL,NULL,NULL,NULL,NULL,'UNVERIFIED')");
    db.exec("INSERT INTO preparation_steps VALUES ('v1',1,'Gotuj',10,NULL,NULL)");
    const migration = sql(generated("CookbookDatabase_AutoMigration_4_5"));
    migration.forEach(statement => db.exec(statement));
    const count = table => db.prepare("SELECT COUNT(*) AS n FROM " + table).get().n;
    const snapshot = () => schema(5).map(e => db.prepare("SELECT * FROM " + e.tableName).all());
    assert.equal(count("shopping_items"), 1);
    db.exec("INSERT INTO shopping_omissions VALUES ('r1','plan:MASS:sol')");
    db.exec("INSERT INTO shopping_adjustments VALUES ('plan:MASS:maka','r1','-10','GRAM')");
    const modified = [...original];
    modified[1] = "Nowy tytuł";
    db.exec("BEGIN");
    db.exec("DELETE FROM preparation_variants WHERE recipeId='r1'");
    db.prepare(update("recipes")).run(...modified, "r1");
    db.prepare(update("shopping_recipe_selections")).run("r1", 6, 0, "r1");
    db.exec("COMMIT");
    assert.equal(count("preparation_steps"), 0);
    assert.equal(count("favorites"), 1);
    assert.equal(count("shopping_omissions"), 1);
    assert.equal(count("shopping_adjustments"), 1);
    assert.equal(db.prepare("SELECT servings FROM shopping_recipe_selections").get().servings, 6);
    const before = snapshot();
    db.exec("BEGIN");
    db.prepare("INSERT INTO recipes VALUES (?,?,?,?,?,?,?,?,?,?,?)").run("r2", ...original.slice(1));
    db.exec("INSERT INTO favorites VALUES ('r2',20); DELETE FROM shopping_items");
    assert.throws(() => db.exec("INSERT INTO shopping_omissions VALUES ('missing','plan:MASS:sol')"), /FOREIGN KEY/);
    db.exec("ROLLBACK");
    assert.deepEqual(snapshot(), before);
    db.exec("DELETE FROM shopping_recipe_selections");
    assert.equal(count("shopping_omissions"), 0);
    assert.equal(count("shopping_adjustments"), 0);
    assert.equal(count("favorites"), 1);
    assert.deepEqual(db.prepare("PRAGMA foreign_key_check").all(), []);
  } finally {
    db.close();
  }
});
