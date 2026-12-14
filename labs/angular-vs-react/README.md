# Angular vs. React for Beginners: Same App, Different Defaults

[Learning Hub article](https://www.homannsoftware.com/2026/12/14/angular-vs-react/) (proposed URL for editorial review). Proposed Git tag `angular-vs-react-v1.0.0`, folder `labs/angular-vs-react`.

## Run the two production builds

Use a maintained Node.js 24.x from 24.15 onward or 26.x with npm. Tested on Windows x64 with Node 24.17.0, npm 11.13.0, Playwright 1.66.0 and headless Chromium 160.0.8195.19. Prefer a short path on Windows. The first install needs access to npm and the Playwright browser CDN. On a minimal Linux system install the browser's system dependencies too (see [Playwright](https://playwright.dev/docs/browsers)). No global Angular CLI, Vite, Java, external API, keys or database required.

From this directory, next to package.json, run these commands. On Windows use npm.cmd and npx.cmd if PowerShell blocks the script shims.

```sh
npm ci --ignore-scripts
npx playwright install chromium --only-shell
npm run build
npm test
npm start
```

Open [Angular](http://127.0.0.1:4173/angular/) or [React](http://127.0.0.1:4173/react/). Port 4173 must be free. Stop with Ctrl+C. Build again after source changes. The test starts its own loopback server on an ephemeral port. It needs both builds but no running npm start process. The shared lockfile pins both apps and the test harness. The React build invokes tsc explicitly before Vite. Angular builds with strict template checking. Vite may warn about React Router's "use client" directives during bundling. Both entry points run entirely in the browser.

## Try it

1. Choose Cordless drill. Request a loan with the name blank. Then enter Alex.
2. Enter a pickup note. Paste 121 letters and shorten to 120. Count uses JavaScript string length (UTF-16 code units). A visible error replaces silent clipping.
3. Turn on Simulate server error, send and wait about 1.8 seconds. Keep both fields. Clear the checkbox and retry. DEMO-042 acknowledges the request only.
4. Reset returns to the catalogue and discards local inputs. Opening another tool creates a new form. Use invented data. There is no storage.

## Code map

- shared/model.ts holds fictional tools, request construction, types and limit. shared/style.css and tools.svg supply both UIs.
- angular/main.ts registers standalone components, hash routes, the injected LoanApi and reactive controls. angular/request.html displays the form.
- react/main.tsx uses a Data Mode hash router. A loader selects a local item. A fetcher submits to the route action, which uses fetch.
- serve.mjs serves dist/angular/browser and dist/react and handles POST ./api/requests relative to either app. The JSON body contains toolId and borrower strings, plus an optional pickupNote string of up to 120 units. An empty note is omitted. The demo-only X-Demo-Fail header is independent of the body. Responses include 200 with {"reference":"DEMO-042"}, simulated 503 and 422 for invalid fields. No persistence, authentication or reservation. Keep this teaching server on loopback. A static host alone cannot answer POSTs.
- test.mjs exercises both production builds, the invalid path without a POST, exact JSON, pending, simulated failure, retry, reset, omitted notes and direct API rejection. The editorial package adds iframe and gallery checks.

## Licence

Original code and lab documentation use the repository MIT LICENSE. See THIRD-PARTY-NOTICES.txt for dependency notices. Keep these with distributed builds, including Angular's generated 3rdpartylicenses.txt. Browser binaries, dependencies and generated output are excluded from the source ZIP.
