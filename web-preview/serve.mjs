import { createReadStream, statSync } from 'node:fs';
import { createServer } from 'node:http';
import { extname, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';
import { photoService } from './photo-api.mjs';
import { timingSafeEqual } from 'node:crypto';
import { createInterface } from 'node:readline/promises';
import { Writable } from 'node:stream';

const root = resolve(fileURLToPath(new URL('.', import.meta.url)));
const port = Number(process.env.PORT || 4173);
const requested = process.argv.includes('--openai');
const pin = requested && process.env.COOKBOOK_ADULT_PIN;
const active = requested && process.stdin.isTTY && process.stdout.isTTY && /^\d{6,12}$/.test(pin);
async function confirmAdult(cancel) {
  const terminal = createInterface({input:process.stdin, terminal:true,
    output:new Writable({write(_chunk,_encoding,done){done();}})});
  const signal = AbortSignal.any([cancel,AbortSignal.timeout(60_000)]);
  try {
    process.stdout.write('\nPłatna analiza jednego zdjęcia w OpenAI. Kod dorosłego (Enter anuluje): ');
    const answer = await terminal.question('',{signal});
    return answer.length === pin.length && /^\d+$/.test(answer) &&
      timingSafeEqual(Buffer.from(answer),Buffer.from(pin));
  } catch { return false; }
  finally { terminal.close(); process.stdin.pause(); process.stdout.write('\n'); }
}
const photo = photoService(port, active && process.env.OPENAI_API_KEY, fetch, active ? confirmAdult : undefined);
if (requested && (!active || !process.env.OPENAI_API_KEY)) {
  console.warn('Tryb lokalny. Analiza wymaga terminala, klucza API i kodu dorosłego.');
}
const mime = { '.html':'text/html; charset=utf-8', '.css':'text/css; charset=utf-8', '.js':'text/javascript; charset=utf-8', '.json':'application/json; charset=utf-8', '.png':'image/png', '.jpg':'image/jpeg', '.jpeg':'image/jpeg', '.webp':'image/webp', '.mp4':'video/mp4' };

createServer((request, response) => {
  let pathname;
  try { pathname = decodeURIComponent(new URL(request.url, 'http://localhost').pathname); }
  catch { response.writeHead(400).end('Bad request'); return; }
  if (pathname.startsWith('/api/')) return photo(request, response, pathname);
  if (pathname === '/') pathname = '/index.html';
  const file = resolve(root, `.${pathname}`);
  if (!Object.hasOwn(mime, extname(file))) { response.writeHead(404).end(); return; }
  if (file !== root && !file.startsWith(root + sep)) { response.writeHead(403).end('Forbidden'); return; }
  try {
    const info = statSync(file);
    if (!info.isFile()) throw new Error('Not a file');
    response.writeHead(200, { 'Content-Type': mime[extname(file)] || 'application/octet-stream', 'Cache-Control':'no-store' });
    createReadStream(file).pipe(response);
  } catch { response.writeHead(404, { 'Content-Type':'text/plain; charset=utf-8' }).end('Not found'); }
}).listen(port, '127.0.0.1', () => console.log(`Książka Kucharska preview: http://127.0.0.1:${port}`));
