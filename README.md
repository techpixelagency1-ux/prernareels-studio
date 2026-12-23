# PrernaReels Studio — प्रेरणा रील्स

Daily Hindi quote card & Instagram caption creator built specifically for **@prernareels**.

Generate **1 to 10 cohesive Hindi shayari, motivation, feelings, and nazm posts daily** using **5 fixed signature handmade-paper designs**, complete with ready-to-edit Instagram captions, properly spelled hashtags (`#shayari`, `#motivation`, `#kavita`, `#prernareels`), a live 3-column Instagram dark-mode grid preview, and crisp **1080px PNG / ZIP export**.

## Features

- **5 Signature Fixed Editorial Designs** (gallery-grade paper & atmospheric textures stored in `public/templates/`):
  - **Torn Cotton Blush** — dusty rose matte backdrop with diagonal deckled handmade white paper
  - **Scrapbook Floral** — warm sand linen, kraft layers, washi-taped wildflower & chamomile daisy
  - **Vintage Parchment** — aged honey-sepia scroll with inkpot & quill
  - **Moody Charcoal** — deep espresso-charcoal twilight vignette with delicate corner twigs
  - **Minimal Ivory Stamp** — cotton rag ivory paper with soft blush watercolor circle
- **Fixed Brand Lock**: Lock one signature aesthetic across your entire Instagram feed for instant visual consistency.
- **Daily Batch Generator (1–10 posts)**: Curated library of 52+ original Hindi quotes across 6 categories (`Motivation & Safar`, `Dil Ki Baat`, `Khamoshi & Akelepan`, `Zindagi & Haqeeqat`, `Aatmasamman`, `Nazm & Ehsaas`) with automatic duplicate avoidance via `localStorage`.
- **Optional AI Mode**: Add your own free Google Gemini API key inside **Settings** (stored locally in your browser only) to write unlimited new Hindi quotes & captions on demand.
- **Inline Live Editor**: Edit quote text, author signature, top label, template style, Devanagari font (`Tiro Devanagari Hindi`, `Noto Serif Devanagari`, `Kalam`, `Hind`), alignment, size, brightness, caption, and hashtags with real-time Canvas preview.
- **One-Click Exports**:
  - HD **1080×1080** (`1:1`), **1080×1350** (`4:5`), and **1080×1920** (`9:16` Reel Cover) PNG downloads
  - **Download All as ZIP** (includes every PNG + `captions-and-hashtags.txt`)
  - **Copy Caption & Hashtags** per post or all captions bundled together
- **Instagram Grid Preview & Streak Archive**: Preview how your upcoming batch looks stacked 3-across in Instagram dark mode, mark posts as posted, and track your daily posting streak.

## Run Locally

```bash
npm install
npm run dev
```

## Build for Production

```bash
npm run build
npm run preview
```

## Deploy to Vercel (1-Click)

1. Push this repository to GitHub (already done for `prernareels-studio`!).
2. Go to [vercel.com/new](https://vercel.com/new) and sign in with GitHub.
3. Import your `prernareels-studio` repository.
4. Framework Preset is automatically detected as **Vite** (`vercel.json` is pre-configured):
   - Build Command: `npm run build`
   - Output Directory: `dist`
5. Click **Deploy** — your live PrernaReels Studio landing page & app will be online in under a minute!
