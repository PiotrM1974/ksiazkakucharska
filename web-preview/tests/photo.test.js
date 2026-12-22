const test = require('node:test');
const assert = require('node:assert/strict');
const { Readable } = require('node:stream');
const { EventEmitter } = require('node:events');
const jpeg = [255,216,255,192,0,11,8,0,1,0,1,1,1,17,0,255,218,0,8,1,1,0,0,63,0,42,255,217];

async function run({key='test', method='POST', path='/api/photo', origin='http://localhost:4275', confirm='confirm',
  bytes=jpeg, send=()=>{throw Error('offline')},authorize=async()=>true,service}={}) {
  const {photoService} = await import('../photo-api.mjs');
  const req = Readable.from([Buffer.from(bytes)]);
  req.method = method;
  req.headers = {origin,host:'localhost:4275','x-cookbook-photo':confirm,'content-type':'image/jpeg'};
  let status, body;
  const res = {
    writeHead(code){status=code;return this;},
    end(text){body=JSON.parse(text);}
  };
  await (service || photoService(4275,key,send,authorize))(req,res,path);
  return {status,body};
}

test('Stan AI nie udostępnia klucza. Brak klucza wyłącza wysyłkę',async()=>{
  assert.deepEqual(await run({method:'GET',path:'/api/photo/status'}),{status:200,body:{enabled:true}});
  assert.equal((await run({key:''})).status,404);
});
test('Obce źródło, brak potwierdzenia i błędny format blokują wysyłkę',async()=>{
  assert.equal((await run({origin:'https://example.com'})).status,403);
  assert.equal((await run({confirm:''})).status,403);
  assert.equal((await run({bytes:[0,1]})).status,415);
});
test('Rozpoznanie zdjęcia z przykładowej odpowiedzi OpenAI',async()=>{
  const labels = {dish:'Deruny',ingredients:['ziemniaki','cebula']};
  let payload;
  const result = await run({send:async(url,params)=>{
    payload=JSON.parse(params.body);
    return {ok:true,json:async()=>({status:'completed',output:[{type:'message',content:[
      {type:'output_text',text:JSON.stringify({...labels,note:'skip'})}]}]})};
  }});
  assert.equal(payload.store,false);
  assert.equal(payload.text.format.strict,true);
  assert.match(payload.input[0].content[1].image_url,/^data:image\/jpeg;base64,/);
  assert.deepEqual(result,{status:200,body:labels});
});
test('Nie pokazuj treści błędów dostawcy i odrzuć niepełną odpowiedź',async()=>{
  assert.deepEqual(await run({send:async()=>({ok:false,status:401,text:'sensitive'})}),{status:401,body:{}});
  assert.equal((await run({send:async()=>({ok:true,json:async()=>({status:'incomplete'})})})).status,502);
});

test('Bez autoryzacji lub po odmowie żadne zdjęcie nie opuszcza serwera',async()=>{
  let sent = 0;
  const send = async()=>{sent++;throw Error('offline');};
  assert.equal((await run({authorize:null,send})).status,404);
  assert.equal((await run({authorize:async()=>false,send})).status,403);
  assert.equal((await run({bytes:[255,216,255,217],send})).status,415);
  const huge = jpeg.slice();
  huge[7] = 9;
  assert.equal((await run({bytes:huge,send})).status,415);
  assert.equal(sent,0);
});

test('Limit prób obejmuje nieudane połączenia i blokuje natychmiastową powtórkę',async()=>{
  const {photoService} = await import('../photo-api.mjs');
  let time=0, sent=0;
  const service = photoService(4275,'test',async()=>{sent++; throw Error('offline');},async()=>true,()=>time);
  for(let i=0;i<5;i++){
    assert.equal((await run({service})).status,502);
    assert.equal((await run({service})).status,429);
    time+=30000;
  }
  assert.equal((await run({service})).status,429);
  assert.equal(sent,5);
});

test('Zamknięcie okna w czasie potwierdzania wyklucza wysyłkę mimo późniejszej zgody',async()=>{
  const {photoService} = await import('../photo-api.mjs');
  const req = Readable.from([Buffer.from(jpeg)]);
  req.method = 'POST';
  req.headers = {origin:'http://localhost:4275',host:'localhost:4275','x-cookbook-photo':'confirm','content-type':'image/jpeg'};
  const res = new EventEmitter();
  let sent=0, cancelled=false;
  const service = photoService(4275,'test',async()=>{sent++;},async signal=>{
    res.emit('close');
    cancelled = signal.aborted;
    return true;
  });
  await service(req,res,'/api/photo');
  assert.equal(cancelled,true);
  assert.equal(sent,0);
});

test('Same przyprawy nie wskazują dania, kolejność składników i katalogu nie zmienia wyniku',()=>{
  const rank = require('../photo.js');
  const recipes = ['b','a'].map(id=>({id,title:'Jajecznica',ingredients:['jajka','masło','sól'].map(name=>({name}))}));
  const key = value=>value.toLowerCase().replaceAll('ó','o').replaceAll('ł','l');
  const ids = (input,rows=recipes)=>rank(rows,'',input,key,key).map(row=>row.recipe.id);
  assert.deepEqual(ids(['sól','pieprz','woda']),[]);
  assert.deepEqual(ids(['masło','jajka']),['a','b']);
  assert.deepEqual(ids(['jajka','masło','sól'],recipes.slice().reverse()),['a','b']);
});
