const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const hash = data => require('node:crypto').createHash('sha256').update(data).digest('hex');
const assets = path.resolve(__dirname,'../../app/src/main/assets');
const batch50 = require('../../catalog-staging/polish-batch-06.json');
const batch80 = require('../../catalog-staging/polish-batch-07.json');
const catalog = require('../../app/src/main/assets/staged-recipes.json').recipes;
const steps = require('../../catalog-staging/media/visual-review-queue.json').steps;
const images = require('../../app/src/main/assets/step-photo-assignments.json');
const core = require('../data/recipes.json');
const Clock = require('../clock.js');
const clock = new Clock();
test('Minutnik podaje czynność chłodzenia wafli po dociśnięciu', () => {
  assert.equal(clock.options('Dociśnij i schłódź 120 minut.')[0].action,'Schłódź');
});

for (const [prefix, {recipes}, size, count] of [['pl50-',batch50,50,10], ['pl80-',batch80,80,20]]) {
test(`Polska • po ${count} propozycji na posiłek i wyszukiwanie bez polskich znaków`, () => {
  const vm=require('node:vm');
  const app=fs.readFileSync(path.join(__dirname,'../app.js'),'utf8');
  const cut=(a,b)=>app.slice(app.indexOf(a),app.indexOf(b,app.indexOf(a)));
  const env={window:{}};
  vm.runInNewContext(fs.readFileSync(path.join(__dirname,'../data/nutrition.js'),'utf8')+
    '\n'+cut('const stepDeviceRules =','const stepPhotos =')+
    cut('const nutritionKeys =','function saveList(')+
    cut('const searchKey =','function renderRecipes()')+
    cut('function normalizeStagedRecipe(','const existingRecipes ='),env);
  const added=catalog.filter(r=>r.id.startsWith(prefix)).map(env.normalizeStagedRecipe);
  assert.equal(added.length,size);
  if(size===50) for (const id of ['pl50-12','pl50-40','pl50-47','pl50-48']) {
    const r=added.find(x=>x.id===id);
    assert.ok(r.ingredients.some(i=>i.preparation==='do głębokiego smażenia' && i.quantity>=500 && !i.optional),id);
    assert.equal(env.estimateLiveCalories(r,1,{}),null);
    assert.equal(env.withCatalogCalories(r).kcalPerServing,r.sourceKcalPerServing);
  }
  const meals = [['Śniadania','sniadanie'],['Dania główne','obiady'],['Kolacje','kolacja']];
  if(size===50) meals.push(['Przekąski','przekaska']);
  meals.push(['Desery','deser']);
  for(const [index,[category,keyword]] of meals.entries()){
    const results=added.filter(r=>env.recipeMatches(r,[keyword],{category,cuisine:'Polska'}));
    assert.equal(results.length,count,category);
    assert.ok(results.every(r=>Math.floor((Number(r.id.slice(-2))-1)/count)===index));
  }
  assert.equal(added.filter(r=>env.recipeMatches(r,['kolacje'],{cuisine:'Polska'})).length,count);
});

test(`Polska • ${size} nowych dań z ilościami, kaloriami, czasem i źródłami`, () => {
  const others = [...core,...catalog.filter(r => !r.id.startsWith(prefix))];
  const titles = new Set(others.map(r => r.title.toLowerCase().trim()));
  assert.equal(recipes.length,size);
  assert.equal(new Set(recipes.map(r=>r.id)).size,size);
  for (const r of recipes) {
    const title = r.title.toLowerCase().trim();
    assert.ok(!titles.has(title),r.title);
    titles.add(title);
    assert.ok(r.ingredients.every(i=>i.name.trim() && i.unit && Number(i.quantity)>0),r.id);
    assert.ok(r.servings>0 && r.nutrition.kcalPerServingEstimate>0,r.id);
    assert.ok(r.sources.length && r.sources.every(s=>new URL(s.url).protocol==='https:' && s.publisher),r.id);
    const item = catalog.find(q=>q.id===r.id);
    assert.equal(item.cuisine,'Polska');
    assert.deepEqual(item.variants,r.variants);
    assert.equal(r.variants.length,1);
    const v=r.variants[0];
    assert.ok(v.steps.length>=3 && v.steps.every(s=>s.trim().length>0),r.id);
    for(const [key,duration] of Object.entries(v.stepTimersMinutes || {})){
      const instruction=v.steps[Number(key)-1];
      assert.ok(Number.isInteger(duration) && duration>0 && instruction.includes(duration+' min'),r.id);
      assert.ok(clock.options(instruction).some(x=>x.min<=duration && duration<=x.max),r.id);
    }
  }
});

test(`Polska • zgodne galerie każdego kroku i dwie kopie każdej z ${size} okładek`, () => {
  const covers = new Set();
  for(const r of recipes){
    const cover=catalog.find(t=>t.id===r.id).media.dishPhoto;
    const file=path.basename(cover.path);
    for(const dir of [path.join(assets,'recipes'),path.resolve(__dirname,'../assets/recipes')]){
      assert.equal(hash(fs.readFileSync(path.join(dir,file))),cover.sha256.toLowerCase());
    }
    covers.add(cover.sha256);
    r.variants[0].steps.forEach((text,stepIndex)=>{
      const s=steps.find(s=>s.recipeId===r.id && s.stepIndex===stepIndex);
      assert.equal(s.text,text);
      const rows=images.filter(i=>i.recipeId===r.id && i.stepIndex===stepIndex && i.deviceKind===s.deviceKind);
      assert.ok(rows.length>0,r.id);
      assert.deepEqual(rows.map(i=>i.sha256.toLowerCase()),s.gallery.map(i=>i.sha256.toLowerCase()));
    });
  }
  assert.equal(covers.size,size);
});
}
