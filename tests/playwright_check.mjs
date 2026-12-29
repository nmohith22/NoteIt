import assert from "node:assert/strict";
import fs from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";

const require = createRequire(import.meta.url);
const { chromium } = require("playwright");

const root = process.cwd();
const readmePath = path.join(root, "README.md");
const readme = fs.readFileSync(readmePath, "utf8");

const linkMatch = readme.match(
  /\*\*\[Download NoteIt (\d+\.\d+\.\d+) for Android\]\((https:\/\/github\.com\/nmohith22\/NoteIt\/releases\/download\/v\1\/NoteIt-\1\.apk)\)\*\*/
);
assert.ok(linkMatch, "README.md must contain a versioned NoteIt APK download link");

const [, version, downloadUrl] = linkMatch;
const expectedApkPath = path.join(root, "releases", `NoteIt-${version}.apk`);
assert.ok(fs.existsSync(expectedApkPath), `Missing release APK at ${expectedApkPath}`);
assert.ok(fs.statSync(expectedApkPath).size > 500_000, "Release APK looks unexpectedly small");

const html = `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>NoteIt ${version}</title>
  <style>
    body { font-family: system-ui, sans-serif; margin: 0; padding: 24px; background: #f3f3ee; color: #101014; }
    .card { max-width: 640px; margin: 0 auto; background: #fff; border: 1px solid #cacac2; border-radius: 24px; padding: 24px; }
    a.cta { display: inline-block; margin-top: 12px; padding: 12px 20px; border-radius: 999px; background: #2835f5; color: #fff; text-decoration: none; font-weight: 700; }
  </style>
</head>
<body>
  <main class="card">
    <h1>NoteIt ${version}</h1>
    <p>Unlimited checklists, search inside every note, graphic note themes, and backup/Keep/Docs import.</p>
    <a class="cta" href="${downloadUrl}">Download NoteIt ${version} for Android</a>
  </main>
</body>
</html>`;

const browser = await chromium.launch();
try {
  for (const viewport of [
    { width: 1280, height: 800, label: "desktop" },
    { width: 390, height: 844, label: "mobile" },
  ]) {
    const page = await browser.newPage({ viewport });
    await page.setContent(html, { waitUntil: "domcontentloaded" });
    const cta = page.getByRole("link", { name: `Download NoteIt ${version} for Android` });
    assert.equal(await cta.getAttribute("href"), downloadUrl);
    const box = await cta.boundingBox();
    assert.ok(box && box.height >= 40 && box.x >= 0 && box.x + box.width <= viewport.width, `CTA overflow on ${viewport.label}`);
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth);
    assert.equal(overflow, false, `Horizontal overflow on ${viewport.label}`);
    await page.close();
  }
} finally {
  await browser.close();
}

console.log(`Playwright check passed for NoteIt ${version} -> ${downloadUrl}`);
