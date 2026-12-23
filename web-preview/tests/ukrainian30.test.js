const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const crypto = require('node:crypto');
const root = path.join(__dirname,'../..');
const read = f => fs.readFileSync(path.join(root,f),'utf8');
const android = JSON.parse(read('app/src/main/assets/staged-recipes.json')).recipes;
const catalog = JSON.parse(read('web-preview/data/recipes.json'));
const batch = JSON.parse(read('catalog-staging/ukrainian-batch-03.json'));
const photos = JSON.parse(read('app/src/main/assets/step-photo-assignments.json'));
const queue = JSON.parse(read('catalog-staging/media/visual-review-queue.json')).steps;
const clock = new (require('../clock.js'))();
const app = read('web-preview/app.js');
const cut = (first,last) => app.slice(app.indexOf(first),app.indexOf(last,app.indexOf(first)));
const env = {window:{}};
vm.runInNewContext([read('web-preview/data/nutrition.js'),read('web-preview/data/staged-recipes.js'),
  cut('const stepDeviceRules =','const stepPhotos ='),cut('const nutritionKeys =','function saveList('),
  cut('const searchKey =','function renderRecipes()'),cut('function normalizeStagedRecipe(','const existingRecipes ='),
  cut('function forCatalog(','function variantLabel(')].join('\n'),env);
const web = [...catalog,...env.window.STAGED_RECIPES.map(env.normalizeStagedRecipe)].map(env.forCatalog);
const added = web.filter(r=>r.id.startsWith('ua30-'));

test('Ukraina • 30 odrębnych przepisów dostępnych przez filtr kuchni',()=>{
  assert.equal(added.length,30);
  assert.equal(batch.cuisine,'Ukraińska');
  assert.equal(batch.recipes.length,30);
  const titleKey = r=>r.title.toLowerCase().replace(/[^\p{L}\p{N}]+/gu,'');
  assert.equal(new Set(web.map(r=>r.id)).size,web.length);
  assert.equal(new Set(web.map(titleKey)).size,web.length);
  for (const r of added) {
    assert.ok(env.recipeMatches(r,[],{cuisine:batch.cuisine,category:r.category}),r.id);
    assert.ok(!env.recipeMatches(r,[],{cuisine:'Polska'}),r.id);
    assert.ok(r.kcalPerServing>0 && r.servings>0,r.id);
    const m=env.estimateMacros(r);
    assert.ok(m && !m.missing && [m.protein,m.fat,m.carbs].every(v=>v>=0 && Number.isFinite(v)),r.id);
    assert.ok(Math.abs(4*(m.protein+m.carbs)+9*m.fat-r.kcalPerServing)<0.2*r.kcalPerServing,r.id);
  }
});

test('Ukraina • składniki, źródła, czasy i instrukcje w obu katalogach',()=>{
  for (const r of batch.recipes) {
    const item = android.find(s=>r.id===s.id);
    assert.equal(item.cuisine,batch.cuisine);
    assert.deepEqual(item,JSON.parse(JSON.stringify(env.window.STAGED_RECIPES.find(s=>s.id===r.id))));
    assert.deepEqual(item.variants,r.variants);
    assert.deepEqual(item.ingredients,r.ingredients);
    assert.ok(r.ingredients.every(i=>i.name.trim() && i.unit && Number(i.quantity)>0),r.id);
    assert.ok(r.sources.length && r.sources.every(s=>new URL(s.url).protocol==='https:' && s.publisher),r.id);
    const v=r.variants[0];
    assert.ok(v.steps.length>=3 && v.steps.every(t=>t.trim().length>0),r.id);
    for(const [key,duration] of Object.entries(v.stepTimersMinutes || {})){
      const text=v.steps[Number(key)-1];
      assert.ok(clock.options(text).some(x=>!x.inSeconds && x.min<=duration && duration<=x.max),r.id+' '+key);
    }
  }
});

test('Ukraina • zdjęcia dań i sprawdzone galerie w kolejności kroków',()=>{
  const covers=new Set();
  for (const r of android.filter(r=>r.id.startsWith('ua30-'))) {
    const cover=r.media.dishPhoto;
    for(const dir of ['app/src/main/assets','web-preview/assets']){
      const bytes=fs.readFileSync(path.join(root,dir,'recipes',path.basename(cover.path)));
      assert.equal(crypto.createHash('sha256').update(bytes).digest('hex'),cover.sha256.toLowerCase());
    }
    covers.add(cover.sha256.toLowerCase());
    r.variants[0].steps.forEach((text,stepIndex)=>{
      const s=queue.find(s=>s.recipeId===r.id && s.stepIndex===stepIndex);
      assert.equal(s.text,text);
      assert.equal(s.status,'verified');
      const rows=photos.filter(i=>i.recipeId===r.id && i.stepIndex===stepIndex && i.deviceKind===s.deviceKind);
      assert.ok(rows.length>0,r.id);
      assert.deepEqual(rows.map(i=>i.sha256.toLowerCase()),s.gallery.map(i=>i.sha256.toLowerCase()));
    });
  }
  assert.equal(covers.size,30);
});
