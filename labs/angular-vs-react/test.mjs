import { chromium } from 'playwright';
import assert from 'node:assert/strict';
import { once } from 'node:events';
import { server } from './serve.mjs';

const host = server().listen(0, '127.0.0.1');
await once(host, 'listening');
const root = 'http://127.0.0.1:' + host.address().port;
const browser = await chromium.launch();
const errors = [];
console.log('Node', process.version, process.platform, process.arch, 'Chromium', browser.version());
try {
  for (const app of ['angular','react']) {
    const page = await browser.newPage({ viewport: { width: 460, height: 680 } });
    page.setDefaultTimeout(5000);
    page.on('pageerror', e => { console.error(e); errors.push(e.message); });
    const calls = [];
    page.on('request', r => { if (r.method() === 'POST') calls.push(r.postDataJSON()); });
    const url = root + '/' + app + '/';
    await page.goto(url);
    const drill = page.locator('.item').filter({ hasText: 'Cordless drill' });
    const name = page.locator('#name'), note = page.locator('#note');
    const send = page.locator('.send'), simulate = page.getByRole('checkbox');
    await drill.click();
    await page.waitForURL('**/#/tools/drill');
    await page.reload();
    await name.waitFor();
    await page.getByText('← Catalogue').click();
    await drill.click();
    await send.click();
    await page.getByText(/Enter a name/).waitFor();
    await name.fill('   ');
    await send.click();
    await name.fill('Alex');
    await note.fill('x'.repeat(121));
    await send.click();
    await page.getByText(/Shorten the pickup/).waitFor();
    assert.equal(calls.length, 0);
    console.log(app, 'PASS navigation, reload, empty/blank name, 121 blocked, zero POSTs');
    const full = 'x'.repeat(120);
    await note.fill(full);
    await simulate.check();
    async function submit(status) {
      const reply = page.waitForResponse(r => r.url() === url + 'api/requests');
      await send.click();
      await page.getByText('Sending…', { exact:true }).waitFor();
      assert(await send.isDisabled());
      assert.equal((await reply).status(), status);
    }
    await submit(503);
    await page.getByText(/Request failed/).waitFor();
    assert.equal(await name.inputValue(), 'Alex');
    assert.equal(await note.inputValue(), full);
    assert(await simulate.isChecked());
    await simulate.uncheck();
    await submit(200);
    await page.getByText(/DEMO-042/).waitFor();
    const expected = { toolId: 'drill', borrower: 'Alex', pickupNote: full };
    assert.deepEqual(calls, [expected, expected]);
    console.log(app, 'PASS 120 sent, pending disabled, 503 retains both values, retry 200, exact bodies');
    await page.getByText('Reset').click();
    await drill.click();
    assert.equal(await name.inputValue(), '');
    assert.equal(await note.inputValue(), '');
    assert(!await simulate.isChecked());
    await name.fill('Alex');
    await submit(200);
    await page.getByText(/DEMO-042/).waitFor();
    assert.deepEqual(calls[2], { toolId: 'drill', borrower: 'Alex' });
    assert.equal(calls.length, 3);
    const bad = await page.request.post(url + 'api/requests', { data: { ...expected, pickupNote: full+'x' } });
    assert.equal(bad.status(),422);
    console.log(app, 'PASS reset, absent optional property, API rejects 121 with 422');
    await page.close();
  }
  assert.deepEqual(errors, []);
  console.log('PASS both production SPAs, no uncaught page errors');
} finally { await browser.close(); host.close(); }
