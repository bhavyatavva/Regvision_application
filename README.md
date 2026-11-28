# BaselTrack

Basel IV regulatory reporting operations, data ingestion, validation, calculation, reconciliation, and governance workspace.

## Opening directly in Chrome (via File Explorer)

1. Open the project folder in File Explorer / Finder.
2. Double-click `index.html` (or open it in Chrome via `file://.../index.html`).
3. Click **Login** / **Access BaselTrack** and sign in with any demo account (e.g. `EMP1001` / `Basel@123`).

All workspace modules load offline under `file://` via the pre-built `js/module-bundle.js`.

## Running locally via dev server

```bash
npm install
npm run dev
```

Then open `http://localhost:3000`.

To rebuild `js/module-bundle.js` after editing any HTML under `modules/`:

```bash
node tools/build-bundle.js
```

## Crow's Foot ER Diagram

- `baseltrack-er-diagram.html` — Interactive viewer with **Download SVG**, **Download PNG**, **Download .mmd**, **Download .md**, and **Print / Save PDF** buttons (works via `file://` or `http://localhost:3000/baseltrack-er-diagram.html`).
- `baseltrack-er-diagram.mmd` — Standalone Mermaid ER diagram source.
- `baseltrack-er-diagram.md` — Markdown documentation containing the full ER diagram.

