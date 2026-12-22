const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const hash = data => require('node:crypto').createHash('sha256').update(data).digest('hex');
const assets = path.resolve(__dirname,'../../app/src/main/assets');
const {recipes} = require('../../catalog-staging/polish-batch-05.json');
const catalog = require('../../app/src/main/assets/staged-recipes.json').recipes;
const steps = require('../../catalog-staging/media/visual-review-queue.json').steps;
const images = require('../../app/src/main/assets/step-photo-assignments.json');
const core = require('../data/recipes.json');
const Clock = require('../clock.js');

test('Polska • chłodzenie w czasie całkowitym i dwa odliczania w jednym kroku', () => {
  const clock = new Clock();
  const soup = recipes.find(r=>r.id==='pl20-05');
  assert.ok(soup.sourceTimesMinutes.preparation>=120);
  const minutes = id => recipes.find(r=>r.id===id).variants[0].steps
    .flatMap(text=>clock.options(text)).map(x=>x.min);
  assert.deepEqual(minutes('pl20-01'),[10,25]);
  assert.deepEqual(minutes('pl20-08'),[10,8]);
  assert.ok(minutes('pl20-05').includes(120));
  const actions=id=>recipes.find(r=>r.id===id).variants[0].steps
    .flatMap(text=>clock.options(text)).map(x=>x.action);
  assert.equal(actions('pl20-19')[0],'Schłódź');
  assert.deepEqual(actions('pl20-16'),['Zasmażaj']);
  assert.deepEqual(actions('pl20-18'),['Gotuj','Praż','Zapiekaj','Odstaw']);
});

test('Polska • 20 nowych dań z ilościami, kaloriami, czasem i źródłami', () => {
  const others = [...core,...catalog.filter(r => !r.id.startsWith('pl20-'))];
  const titles = new Set(others.map(r => r.title.toLowerCase().trim()));
  assert.equal(recipes.length,20);
  assert.equal(new Set(recipes.map(r=>r.id)).size,20);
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
      assert.ok(duration>0 && v.steps[Number(key)-1].includes(duration+' min'),r.id);
    }
  }
});

test('Polska • zgodne galerie każdego kroku i dwie kopie każdej okładki', () => {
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
  assert.equal(covers.size,20);
});
