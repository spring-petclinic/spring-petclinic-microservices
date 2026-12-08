# Meeting format

An **editable** PowerPoint deck the author can restyle and rearrange.

- **File:** `slides.pptx` in the output folder, 16:9.
- **Content:** write all slide text, tables, notes, and image paths to `slides.json` in the output folder, serialized as JSON, never typed into code.
- **Build:** write a short Node script with [`pptxgenjs`](https://gitbrent.github.io/PptxGenJS/) that reads `slides.json` and saves the deck into the output folder; the script holds layout code only, no content. Keep it as `build-slides.js` beside the deck so the author can edit `slides.json` and re-run it.
- **Install:** ask the author before the first install, then install the exact package in a temp folder: `npm i pptxgenjs@4.0.1 --ignore-scripts --no-audit --no-fund`.
- **Editable:** every headline, bullet, and table is a native PowerPoint text box or table, never text baked into an image. Images are only diagram PNGs and screenshots.
- **Size to the findings:** one slide per idea. Slide 1 is the title plus the goal; then one slide per shape section, split a section with more than 4 bullets or its own visual, and merge sections thin enough to share a slide. Move supporting detail (glossary, full tables, file lists) to **appendix** slides after the closing slide, so the main deck stays focused.
- **One idea per slide:** a headline that states the point, then at most 4 bullets or one visual.
- **Diagrams:** the rendered PNG, scaled to fit while keeping its aspect ratio.
- **Screenshot placeholders:** a dashed box reading `📷 Screenshot (redact secrets and personal or client data): <what to capture> — <why it helps>`, sized where the image will go.
- **Speaker notes:** 1–2 lines per slide in the slide's notes.

Done when the deck opens without errors, its slide count matches the approved outline, and every text element is editable.