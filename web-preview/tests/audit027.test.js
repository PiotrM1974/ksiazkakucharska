const test = require('node:test');
const assert = require('node:assert/strict');
const Clock = require('../clock.js');
const portion = require('../portions.js');
const recipes = [...require('../data/recipes.json'), ...require('../../app/src/main/assets/staged-recipes.json').recipes];
const rows = require('../../app/src/main/resources/portion-rules.json');
const steps = r => (r.variants || r.deviceVariants || r.preparationVariants).flatMap(v => v.steps.map(s => s.instruction ?? s));
const find = id => recipes.find(r => r.id === id);
test('Identyczne reguły porcji, bez zmian czasów i temperatur', () => {
  assert.deepEqual(require('../data/portion-rules.js'), rows);
  const immutable = s => s.match(/\d+(?:[.,]\d+)?\s*(?:°C|minut\p{L}*|godzin\p{L}*)/gu);
  for (const [id,rules] of Object.entries(rows)) {
    const r = find(id);
    const originals = [...steps(r), ...r.ingredients.map(i=>i.preparation)];
    for (const text of Object.keys(rules)) {
      assert.ok(originals.includes(text), id+' '+text);
      assert.equal(portion(id,text,r.servings,r.servings),text);
      for (const n of [1,2,6,12,24,99]) {
        const updated=portion(id,text,n,r.servings);
        assert.doesNotMatch(updated,/[{}]|NaN/);
        assert.deepEqual(immutable(updated),immutable(text),id);
      }
    }
  }
});
test('Podział ilości w karpatce, kaszy i pampuchach',()=>{
  const scaled=(id,i,n)=>portion(id,steps(find(id))[i],n,find(id).servings);
  assert.match(scaled('pl50-18',0,2),/20 g.*62,5 ml/);
  assert.match(scaled('pl50-18',1,2),/62,5 ml.*230 g/);
  assert.match(scaled('pl50-18',2,2),/6 bułeczek/);
  assert.match(scaled('pl50-08',0,1),/200 ml.*50 ml/);
  assert.match(scaled('pl50-42',0,6),/75 g/);
  assert.match(scaled('pl50-42',2,6),/100 g/);
  assert.match(scaled('pl50-42',2,24),/400 g/);
  assert.equal(portion('user','Naczynie 3 l',2,4),'Naczynie 3 l');
});
test('Studzenie i odliczanie 90 sekund',()=>{
  const c=new Clock();
  assert.deepEqual(c.options(steps(find('pl50-42'))[2]).map(o=>o.action),['Studź budyń','Schłódź ciasto']);
  assert.deepEqual(c.options('Smaż 1,5–2 minuty z każdej strony.'),[{action:'Smaż każdą stronę',min:90,max:120,inSeconds:true}]);
  assert.equal(c.options('Gotuj 1,5 minuty.')[0].min,90);
  assert.ok(c.startSeconds(5,90,1000));
  assert.equal(c.remaining(90000),1000);
  assert.equal(c.remaining(91000),0);
});
