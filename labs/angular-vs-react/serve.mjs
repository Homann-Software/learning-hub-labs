import { createServer } from 'node:http';
import { readFile } from 'node:fs/promises';
import { extname, join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
import { setTimeout as wait } from 'node:timers/promises';
import { tools, LIMIT } from './shared/model.ts';

const dir = dirname(fileURLToPath(import.meta.url));
const types = { '.js':'text/javascript', '.css':'text/css', '.svg':'image/svg+xml',
  '.html':'text/html', '.png':'image/png', '.zip':'application/zip', '.txt':'text/plain' };

async function mock(req, res) {
  function reply(status, data) {
    res.writeHead(status, { 'Content-Type':'application/json' });
    res.end(JSON.stringify(data));
  }
  if (!req.headers['content-type']?.startsWith('application/json')) return reply(415, {});
  let raw = '';
  req.setEncoding('utf8');
  for await (const chunk of req) {
    raw += chunk;
    if (raw.length > 8192) return reply(413, {});
  }
  let body;
  try { body = JSON.parse(raw); } catch { return reply(400, {}); }
  if (!tools.some(t => t.id === body?.toolId) ||
      typeof body.borrower !== 'string' || !body.borrower.trim() ||
      (body.pickupNote !== undefined &&
        (typeof body.pickupNote !== 'string' || body.pickupNote.length > LIMIT))) {
    return reply(422, { error: 'Invalid loan request' });
  }
  await wait(1800);
  if (req.headers['x-demo-fail'] === 'true') return reply(503, { error: 'Demo outage' });
  reply(200, { reference: 'DEMO-042' });
}

// The article is optional. Only the preview, images and lab archive are served from it.
export function server(article) {
  return createServer(async (req, res) => {
    res.setHeader('Cache-Control', 'no-store');
    try {
      const path = new URL(req.url, 'http://localhost').pathname;
      if (req.method === 'POST' && /^\/(angular|react)\/api\/requests$/.test(path)) {
        return await mock(req, res);
      }
      if (req.method !== 'GET') throw Error();
      const app = path.match(/^\/(angular|react)\/((?:media\/|assets\/)?[\w-]+\.(?:html|css|js|svg|txt))?$/);
      let file;
      if (app) {
        file = join(dir, app[1] === 'angular' ? 'dist/angular/browser' : 'dist/react', app[2] || 'index.html');
      } else if (article && /^\/(?:preview\.html|media\/[\w-]+\.png|angular-vs-react-1\.0\.0\.zip)?$/.test(path)) {
        file = join(article, path === '/' ? 'preview.html' : path.slice(1));
      } else if (path === '/') {
        res.setHeader('Content-Type','text/html');
        return res.end('<h1>Tool library</h1><a href="/angular/">Angular</a> | <a href="/react/">React</a>');
      } else throw Error();
      const bytes = await readFile(file);
      res.setHeader('Content-Type', types[extname(file)]);
      res.end(bytes);
    } catch { res.writeHead(404).end('Unavailable'); }
  });
}

if (import.meta.main) {
  server().listen(4173,'127.0.0.1', () => console.log('Open http://127.0.0.1:4173/'));
}
