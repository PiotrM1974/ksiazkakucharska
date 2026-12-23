const test = require('node:test');
const assert = require('node:assert/strict');
const portionText = require('../portions.js');
const Clock = require('../clock.js');
const clock = new Clock();
const data = require('../../app/src/main/assets/staged-recipes.json').recipes;
const { recipes } = require('../../catalog-staging/polish-batch-07.json');
const recipe = n => data.find(r => r.id === 'pl80-' + String(n).padStart(2, '0'));
const method = n => recipe(n).variants[0];
function instruction(n,step,servings=recipe(n).servings) {
  return portionText(recipe(n).id,method(n).steps[step-1],servings,recipe(n).servings);
}

test('Porcje • ułamki jajek, białek i żółtek mają taką samą precyzję jak lista', () => {
  const cases = [[39,1,2],[39,2,2],[61,2,3],[63,1,3],[64,1,2],[64,3,2],[67,2,5],
    [68,1,4],[68,3,4],[69,2,4],[70,2,6],[72,2,3],[74,1,6],[75,1,4],[76,1,3],
    [77,2,3],[78,2,5],[78,3,5],[79,1,4],[80,1,2]];
  for(const [n,k,qty] of cases){
    const base=recipe(n).servings;
    for(let servings=1;servings<=99;servings++){
      if(servings===base)continue;
      const number=String(Math.round(qty*servings/base*1000)/1000).replace('.',',');
      assert.ok(instruction(n,k,servings).includes('('+number+' szt.'),[n,k,servings].join('/'));
    }
  }
  assert.match(instruction(22,2,2),/6 pulpetów/);
  assert.match(instruction(43,3,2),/4 kotlety/);
  for(const n of [1,2,6,24,99]) assert.equal(instruction(72,1,n),instruction(72,1));
});

test('Etapy pieczenia i chłodzenia • prawidłowe temperatury i minutniki', () => {
  for(const [n,t1,t2] of [[2,240,220],[64,180,100]]){
    assert.ok(method(n).program.includes(t1+'°C') && method(n).program.includes(t2+'°C'));
    assert.ok(method(n).temperatureCelsius == null);
  }
  const opts=(n,k)=>clock.options(instruction(n,k));
  assert.deepEqual(opts(26,2).map(o=>o.action),['Smaż','Obsmaż']);
  assert.deepEqual(opts(2,3).map(o=>o.action),['Piecz','Dopiecz']);
  assert.equal(opts(64,3)[0].action,'Piecz');
  assert.equal(opts(42,5)[0].action,'Chłodź');
  assert.match(instruction(42,5),/w lodówce co najmniej 6 godzin/);
  for(const [n,k] of [[49,1],[69,4],[76,1]])assert.ok(opts(n,k).some(o=>o.min===60));
  for(const [n,k] of [[12,2],[14,2],[28,2],[33,4],[38,1],[46,1]])assert.ok(opts(n,k).some(o=>o.min===1 && !o.inSeconds));
});

test('Polska • po zmianie porcji zachowane są temperatury wewnętrzne i wskazówki obróbki', () => {
  assert.equal(recipes.length,80);
  for(const s of [1,2,4,8,12,24]){
    assert.match(instruction(14,3,s),/białko i żółtko/);
    assert.match(instruction(22,4,s),/71°C przez 17 sekund/);
    assert.match(instruction(23,2,s),/bez nadzienia/);
    assert.match(instruction(23,3,s),/2,2 kg/);
    for(const [n,k] of [[23,4],[31,3],[48,4]])assert.match(instruction(n,k,s),/74°C/);
  }
});
