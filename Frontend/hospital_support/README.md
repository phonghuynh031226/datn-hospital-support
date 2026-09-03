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

## Verification

```sh
npm run build
npm run test:validation
```

The migration was compared against a separate v3 production build at 1440px and 390px widths. Browser checks use deterministic empty API responses and synthetic users for role-specific layouts, not production accounts. Populated tables, modal states, external fonts/icons and live backend workflows still need normal application QA.
