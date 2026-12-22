'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const Clock = require('../clock.js');
const {recipes} = require('../../catalog-staging/air-fryer-bonus-batch-2.json');
const {steps} = require('../../catalog-staging/media/visual-review-queue.json');
const files = require('../../app/src/main/assets/step-photo-assignments.json');
const android = require('../../app/src/main/assets/staged-recipes.json').recipes;
const core = require('../data/recipes.json');
const clock = new Clock();
const ids = new Set(recipes.map(r=>r.id));
test('20 różnych dań na dwie porcje z ustawieniami ogólnego Airfryera',()=>{
  assert.equal(recipes.length,20);
  assert.equal(ids.size,20);
  const old = [...core,...android.filter(r=>!ids.has(r.id))];
  const names = new Set(old.map(x=>x.title.toLowerCase()));
  for (const r of recipes) {
    const [v] = r.variants;
    assert.ok(!names.has(r.title.toLowerCase()),r.title);
    names.add(r.title.toLowerCase());
    assert.equal(r.servings,2);
    assert.ok(r.ingredients.every(i=>i.name && i.quantity>0 && i.unit));
    assert.ok(r.sources.length && r.sources.every(s=>s.url.startsWith('https://')));
    assert.ok(r.nutrition.kcalPerServingEstimate>0);
    assert.equal(r.variants.length,1);
    assert.match(v.device,/^air[ -]?fryer$/i);
    assert.ok(!v.deviceModel);
    assert.equal(v.steps.length,3);
    assert.equal(v.timeMinutes.min,r.sourceTimesMinutes.cooking);
    assert.equal(v.timeMinutes.max,r.sourceTimesMinutes.cooking);
    assert.ok(v.steps[1].includes(v.temperatureCelsius+'°C'));
    assert.equal(v.stepTimersMinutes[2],r.sourceTimesMinutes.cooking);
  }
});
test('Czas pieczenia, przypomnienie w połowie i odpoczynek schabu',()=>{
  for (const r of recipes) {
    const v=r.variants[0], time=r.sourceTimesMinutes.cooking;
    assert.deepEqual(clock.options(v.steps[1]),[{action:'Piecz',min:time,max:time}],r.title);
    for (const [step,minutes] of Object.entries(v.stepTimersMinutes)) {
      const options=clock.options(v.steps[Number(step)-1]);
      assert.equal(options.length,1,r.title);
      assert.equal(options[0].min,minutes,r.title);
      if (step==='3') assert.equal(options[0].action,['air20-07','air20-17'].includes(r.id)?'Odstaw':'Dopiecz',r.title);
    }
    const expected=['air20-17','air20-18','air20-19','air20-20'].includes(r.id) ? 'Sprawdź potrawę' :
      /potrząśnij/i.test(v.steps[1]) ? 'Potrząśnij koszem' :
      /obróć/i.test(v.steps[1]) ? 'Obróć' : null;
    assert.equal(clock.halfway(v.steps[1],v.steps[2]),expected,r.title);
  }
  assert.deepEqual(clock.options(recipes.find(r=>r.id==='air20-07').variants[0].steps[2]),[{action:'Odstaw',min:3,max:3}]);
});
test('Katalog, zdjęcia dań i 60 kolejnych kroków na obu platformach',()=>{
  const digest = new Set();
  for(const r of recipes){
    const live=android.find(a=>a.id===r.id);
    assert.equal(live?.title,r.title);
    assert.deepEqual(live.variants,r.variants);
    const cover=live.media.dishPhoto;
    const gallery=steps.filter(s=>s.recipeId===r.id);
    assert.equal(gallery.length,3);
    const verify=(dir,name,sha)=>{
      for(const root of ['../../app/src/main/assets','../assets']){
        const file=fs.readFileSync(path.resolve(__dirname,root,dir,path.basename(name)));
        assert.equal(crypto.createHash('sha256').update(file).digest('hex'),sha.toLowerCase());
      }
    };
    verify('recipes',cover.path,cover.sha256);
    for(const [index,s] of gallery.entries()){
      assert.equal(s.status,'verified');
      assert.equal(s.deviceKind,'AIR_FRYER');
      assert.equal(s.stepIndex,index);
      assert.equal(s.text,r.variants[0].steps[index]);
      assert.ok(s.gallery.length);
      for(const g of s.gallery){
        const m=files.find(a=>a.recipeId===r.id&&a.deviceKind==='AIR_FRYER'&&a.stepIndex===index&&a.sha256.toLowerCase()===g.sha256);
        assert.ok(m,s.key);
        verify('steps',m.path,m.sha256);
        digest.add(g.sha256);
      }
    }
  }
  assert.equal(digest.size,60);
});
