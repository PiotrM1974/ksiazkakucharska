const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const path=require('node:path');
const read=f=>fs.readFileSync(path.join(__dirname,'..',f),'utf8');
const android=JSON.parse(read('app/src/main/assets/staged-recipes.json')).recipes;
const core=JSON.parse(read('web-preview/data/recipes.json'));
const app=read('web-preview/app.js');
const section=(first,last)=>app.slice(app.indexOf(first),app.indexOf(last,app.indexOf(first)));
const env={window:{}};
vm.runInNewContext(read('web-preview/data/nutrition.js')+'\n'+read('web-preview/data/staged-recipes.js')+'\n'+
  section('function stagedCategory(name)','const stepPhotos =')+
  section('const nutritionKeys =','function saveList(')+
  section('function normalizeStagedRecipe(','const existingRecipes ='),env);
assert.deepEqual(JSON.parse(JSON.stringify(env.window.STAGED_RECIPES)),android);
const staged=android.map(env.normalizeStagedRecipe);
const catalog=[...core,...staged].map(env.withCatalogCalories);
const timed=catalog.flatMap(x=>x.preparationVariants.flatMap(v=>v.steps)).filter(s=>s.durationMinutes!=null);
const unknown=catalog.filter(x=>x.kcalPerServing==null).map(x=>x.id);
console.log({catalog:catalog.length,timed:timed.length,unknown});
assert.equal(catalog.length,new Set(catalog.map(x=>x.id)).size);
assert(timed.length>=112);
for(const [i,r] of android.entries()) {
  const view=staged[i];
  if(r.category==='Dodatki') assert.equal(view.category,'Dodatki');
  const times=r.sourceTimesMinutes, min=times.cookingMin??times.cooking??0,max=times.cookingMax??min;
  if(max>0) assert.equal(view.cookingMinutes,Math.trunc((min+max)/2),view.id);
  for (const [j,v] of (r.variants??r.deviceVariants).entries()) {
    for(const [order,duration] of Object.entries(v.stepTimersMinutes??{})) {
      const step=view.preparationVariants[j].steps[Number(order)-1];
      assert.equal(step.durationMinutes,duration);
      assert(step.instruction.includes(duration+' min'));
    }
  }
}
for(const [raw,unit] of [['ml; 1 puszka','ml'],['ml; mała puszka','ml'],['g; 2 ząbki','g'],['ząbek','ząbek'],['ząbków','ząbek'],['kromki','kromka'],['płaska łyżeczka','łyżeczka'],['plastry','plaster']]) {
  assert.equal(env.stagedIngredient({unit:raw}).unit,unit);
}
assert.equal(env.stagedIngredient({unit:'ml; mała puszka'}).preparation,'mała puszka');
assert.equal(env.estimateLiveCalories({ingredients:[{name:'Mleko kokosowe',unit:'ml',quantity:400},{name:'Czosnek',unit:'ząbek',quantity:2}]},1,{}),796);
assert.equal(env.estimateLiveCalories({ingredients:[{name:'Fasola',unit:'g',quantity:400}]},1,{}),null);
const appKcal=catalog.filter(x=>/tandoori|egg foo|tamagoyaki|ciasto cytrynowe/i.test(x.title));
console.log(appKcal.map(r=>[r.title,r.kcalPerServing,r.preparationMinutes+r.cookingMinutes]));
if (process.argv.includes('--android')) {
  const rows=JSON.parse(read('build/catalog-parity.json'));
  const errors=[];
  assert.equal(Object.keys(rows).length,catalog.length);
  for(const r of catalog) {
    const adjusted=env.estimateLiveCalories(r,1,{0:125});
    const web={
      category:r.category,minutes:r.preparationMinutes+r.cookingMinutes,
      kcal:r.kcalPerServing,adjusted:adjusted==null?null:Math.round(adjusted/r.servings),
      timers:r.preparationVariants.flatMap(v=>v.steps.map(s=>s.durationMinutes??0)),
      units:r.ingredients.map(i=>i.unit)
    };
    for (const [k,v] of Object.entries(web)) {
      if(JSON.stringify(rows[r.id][k]??null)!==JSON.stringify(v??null)) errors.push([r.id,k,rows[r.id][k],v]);
    }
  }
  for (const group of new Set(catalog.map(x=>x.category))) {
    for (const t of [15,30,45,60,Infinity]) {
      const kotlinIds=Object.keys(rows).filter(id=>rows[id].category===group&&rows[id].minutes<=t).sort();
      const webIds=catalog.filter(r=>r.category===group&&r.preparationMinutes+r.cookingMinutes<=t).map(r=>r.id).sort();
      if(JSON.stringify(kotlinIds)!==JSON.stringify(webIds))errors.push([group,t]);
    }
  }
  console.log('Android/web mismatches:',errors.length,errors.slice(0,8));
  assert.equal(errors.length,0);
}
