import { useState } from 'react';
import { createRoot } from 'react-dom/client';
import { createHashRouter, Link, useFetcher, useLoaderData, type ActionFunctionArgs, type LoaderFunctionArgs } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { tools, LIMIT, loan, endpoint, failure, type Receipt } from '../shared/model';
import '../shared/style.css';

function Catalogue() {
  return <>
    <h1>Tool catalogue</h1>
    <p>Choose a tool to request a loan.</p>
    {tools.map(tool => (
      <Link key={tool.id} className="item" to={'/tools/' + tool.id}>
        <span className={'icon ' + tool.id} />
        <span><strong>{tool.name}</strong><small>{tool.spec}</small></span>
      </Link>
    ))}
  </>;
}

function loadTool({ params }: LoaderFunctionArgs) {
  return tools.find(tool => tool.id === params.id) ?? null;
}

async function submitLoan({ request }: ActionFunctionArgs): Promise<Receipt | { error: string }> {
  const { body, simulate } = await request.json();
  try {
    const response = await fetch(endpoint, {
      method: 'POST', signal: request.signal,
      headers: { 'Content-Type': 'application/json', 'X-Demo-Fail': String(simulate) },
      body: JSON.stringify(body)
    });
    if (!response.ok) return { error: failure };
    return await response.json();
  } catch {
    return { error: failure };
  }
}

function RequestForm({ tool }: { tool: typeof tools[number] }) {
  const [borrower, setBorrower] = useState('');
  const [pickupNote, setPickupNote] = useState('');
  const [simulate, setSimulate] = useState(false);
  const [attempted, setAttempted] = useState(false);
  const fetcher = useFetcher<typeof submitLoan>();
  const pending = fetcher.state !== 'idle';
  const tooLong = pickupNote.length > LIMIT;
  const missing = !borrower.trim();
  const result = pending ? undefined : fetcher.data;

  function submit(event: React.FormEvent) {
    event.preventDefault();
    setAttempted(true);
    if (pending || missing || tooLong) return;
    const body = loan(tool.id, borrower, pickupNote);
    fetcher.submit({ body, simulate }, { method: 'post', encType: 'application/json' });
  }

  return <>
    <nav className="row"><Link to="/">← Catalogue</Link><Link to="/">Reset</Link></nav>
    <h1>{tool.name}</h1>
    <p>{tool.spec}</p>
    {result && 'reference' in result ?
      <section className="receipt" role="status">
        <strong>Request received</strong>
        <p>Reference {result.reference} · Awaiting approval</p>
        <Link to="/">Back to catalogue</Link>
      </section> :
      <form onSubmit={submit} noValidate>
        <label htmlFor="name">Name (required)</label>
        <input id="name" required autoComplete="off" placeholder="Use a fictional name" value={borrower}
          readOnly={pending} onChange={e => setBorrower(e.target.value)}
          aria-invalid={attempted && missing} aria-describedby="name-error" />
        <div id="name-error" role="alert">
          {attempted && missing && 'Enter a name, for example Alex.'}
        </div>
        <div className="label"><label htmlFor="note">Pickup note (optional)</label>
          <span className="count" id="count">{pickupNote.length} / {LIMIT}</span>
        </div>
        <textarea id="note" rows={2} value={pickupNote} readOnly={pending}
          onChange={e => setPickupNote(e.target.value)}
          aria-invalid={tooLong} aria-describedby="count note-error" />
        <div id="note-error" role="alert">
          {tooLong && 'Shorten the pickup note to 120 characters.'}
        </div>
        <label className="check"><input type="checkbox" checked={simulate} disabled={pending}
          onChange={e => setSimulate(e.target.checked)} />Simulate server error</label>
        <button className="send" disabled={pending}>{pending ? 'Sending…' : 'Request loan'}</button>
        <div role="status" className="sr">{pending ? 'Sending request' : ''}</div>
        <div role="alert">{result && 'error' in result && result.error}</div>
      </form>}
  </>;
}

function Detail() {
  const tool = useLoaderData<typeof loadTool>();
  return tool ? <RequestForm key={tool.id} tool={tool} /> :
    <><h1>Unknown tool</h1><Link to="/">Catalogue</Link></>;
}

const router = createHashRouter([
  { path: '/', Component: Catalogue },
  { path: '/tools/:id', loader: loadTool, action: submitLoan, Component: Detail }
]);
createRoot(document.querySelector('tool-app')!).render(<RouterProvider router={router} />);
