const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const read = file => fs.readFileSync(__dirname + '/../' + file, 'utf8');
const app = read('app.js');
const slice = (a,b) => app.slice(app.indexOf(a), app.indexOf(b,app.indexOf(a)));
const env = {window:{}};
vm.runInNewContext([
  read('data/nutrition.js'), read('data/staged-recipes.js'),
  slice('const stepDeviceRules =','const stepPhotos ='),
  slice('const nutritionKeys =','function saveList('),
  slice('const searchKey =','function renderRecipes()'),
  slice('function normalizeStagedRecipe(','const existingRecipes ='),
  slice('function forCatalog(','function variantLabel(')
].join('\n'),env);
const catalog = [...JSON.parse(read('data/recipes.json')), ...env.window.STAGED_RECIPES.map(env.normalizeStagedRecipe)].map(env.forCatalog);
const find = (filters, words=[]) => catalog.filter(r => env.recipeMatches(r, words, filters)).map(r=>r.id);

test('nutrition boundaries, missing energy and impossibly high protein', () => {
  const match = (protein, proteinPerServing, kcalPerServing) =>
    env.matchesNutrition({proteinPerServing,kcalPerServing},{protein});
  assert.equal(match('high',20,400), true);
  assert.equal(match('high',19.99,400), false);
  assert.equal(match('source',12,400), true);
  assert.equal(match('source',11.99,400), false);
  assert.equal(match('high',25,null), false);
  assert.equal(match('grams25',25,null), true);
  assert.equal(match('grams25',25,70), false);
  assert.equal(match('source',null,100), false);
  for (const [kcalPerServing,expected] of [[400,'light'],[401,'medium'],[600,'medium'],[601,'large'],[null,null],[0,null]]) {
    assert.deepEqual(['light','medium','large'].filter(energy=>env.matchesNutrition({kcalPerServing},{energy})),expected?[expected]:[]);
  }
});

test('protein measurements exclude extras, unknowns, stock and incompatible units', () => {
  const r={servings:2,ingredients:[
    {name:'PIERS Z KURCZAKA',unit:'kg',quantity:0.2},
    {name:'Jajka',unit:'szt.',quantity:2},
    {name:'Bulion wołowy',unit:'g',quantity:500},
    {name:'Wołowina',unit:'l',quantity:1},
    {name:'Ser feta',unit:'g',quantity:200,optional:true}
  ]};
  assert.equal(env.estimateProtein(r),27.75);
  assert.equal(env.estimateProtein(r,2),27.75);
  assert.equal(env.estimateProtein(r,1,{1:60}),29);
  assert.equal(env.estimateProtein({...r,ingredients:r.ingredients.slice(2)}),null);
});

test('catalog results respect active filters and source data', () => {
  const filters = {category:'Śniadania', cuisine:'Polska', protein:'high', energy:'light'};
  assert.deepEqual(find(filters,['twarozek']),['pl20-11']);
  assert.deepEqual(find({...filters,protein:'grams25'},['twarozek']),[]);
  const high = find({protein:'high'});
  const source = new Set(find({protein:'source'}));
  assert.ok(high.length > 0 && high.every(id=>source.has(id)));
  assert.equal(catalog.find(r=>r.id==='american-chicken-gumbo-01').proteinPerServing,48);
  for (const id of ['japanese-souffle-pancakes-01','bonus-airfryer-crispy-chickpeas']) assert.ok(!high.includes(id));
  assert.deepEqual(find({}),catalog.map(r=>r.id));
});
