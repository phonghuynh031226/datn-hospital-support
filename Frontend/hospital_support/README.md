# Hospital Support frontend

Vue 3 + Vite + Tailwind CSS 4, processed by `@tailwindcss/vite`.

```sh
npm ci
npm run dev
```

After changing dependencies or Vite configuration, restart the development server.

## Styling

- `vite.config.js` registers the Vue and Tailwind Vite plugins. No PostCSS configuration is needed.
- `src/style.css` imports Tailwind, defines the `primary` colors and Be Vietnam Pro font in `@theme`, and contains custom utilities, animations and print styles.
- `src/tailwind-colors.css` preserves the existing palette values so upgrading Tailwind does not recolor the application.
- Keep global resets in `@layer base`; unlayered resets can override Tailwind 4 utilities. Retain the border, placeholder, cursor and date-input compatibility rules unless intentionally redesigning those elements.
- Responsive font sizes sometimes specify line-height (for example `md:text-4xl/10`) to preserve the v3 layout. Gradients use `/srgb` to retain their original interpolation.
- Classes unsupported by v3, such as `py-4.5`, now work in v4. Do not reintroduce them solely to match old source code; check the intended visual spacing first.

Tailwind 4 requires modern browsers: Safari 16.4+, Chrome 111+, or Firefox 128+. See the [official upgrade guide](https://tailwindcss.com/docs/upgrade-guide).

## Deploy frontend on Vercel

- Set Root Directory to `Frontend/hospital_support` and use Node.js 24.
- `vercel.json` sets the Vite build command and `dist` output directory.
- Production always calls `/api` through the Vercel rewrite to Railway so login cookies stay on the frontend origin. `VITE_BACKEND_URL` only overrides the backend during local development; remove obsolete production values to avoid confusion.
- Realtime connects directly to Railway over WSS. Set `VITE_WS_URL` if the backend WebSocket address changes.
- If the Railway hostname changes, update both the API rewrite in `vercel.json` and the production WebSocket URL in `src/services/backend.js` (or set `VITE_WS_URL`).
- Cloudinary image URLs load directly; the old `/images` proxy has been removed.
- Vue Router routes fall back to `index.html`, including when refreshing a nested page.
- On Railway, configure the backend port using `SERVER_PORT` to match the public service target port, or restore `server.port=${PORT:8080}` when using Railway's `PORT` variable. Configure database, mail, Cloudinary and VNPay environment variables there. VNPay return/IPN URLs must point to the deployed frontend/backend instead of localhost.
- Verify login/session persistence, a nested-route refresh, image upload and realtime updates after deployment. A local production build does not verify the remote Railway service.
- After deploying this proxy configuration, log in again to create a session cookie on the frontend domain. In DevTools Network, confirm login and protected API requests use `https://datn.phonghuynh.dev/api/...`, and that subsequent requests include `JSESSIONID`.

## Verification

```sh
npm run build
npm run test:validation
```

The migration was compared against a separate v3 production build at 1440px and 390px widths. Browser checks use deterministic empty API responses and synthetic users for role-specific layouts, not production accounts. Populated tables, modal states, external fonts/icons and live backend workflows still need normal application QA.
