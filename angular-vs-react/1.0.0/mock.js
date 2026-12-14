// Browser-only mirror of serve.mjs for the hosted demos. No form data leaves this page.
(() => {
  const endpoint = new URL('./api/requests', document.baseURI).href;
  window.fetch = async (input, init) => {
    const req = new Request(input, init);
    if (req.url !== endpoint || req.method !== 'POST') throw new TypeError('Demo endpoint only');
    const reply = (status, data) => Response.json(data, { status });
    if (!req.headers.get('content-type')?.startsWith('application/json')) return reply(415, {});
    const raw = await req.text();
    if (raw.length > 8192) return reply(413, {});
    let body;
    try { body = JSON.parse(raw); } catch { return reply(400, {}); }
    if (!['sander','drill','level'].includes(body?.toolId) ||
        typeof body.borrower !== 'string' || !body.borrower.trim() ||
        (body.pickupNote !== undefined &&
          (typeof body.pickupNote !== 'string' || body.pickupNote.length > 120))) {
      return reply(422, {error:'Invalid loan request'});
    }
    await new Promise(resolve => setTimeout(resolve, 1800));
    req.signal.throwIfAborted();
    if (req.headers.get('x-demo-fail') === 'true') return reply(503, {error:'Demo outage'});
    return reply(200, {reference:'DEMO-042'});
  };
})();
