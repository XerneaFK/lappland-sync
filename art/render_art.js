const puppeteer = require("puppeteer-core");
const fs = require("fs");
const path = require("path");

const root = __dirname;
const svgDir = path.join(root, "svg");
const outDir = path.join(root, "png");
const files = fs.readdirSync(svgDir).filter(f => f.endsWith(".svg"));
const only = process.argv.slice(2);
const selected = only.length ? files.filter(f => only.some(o => f.includes(o))) : files;

(async () => {
  const browser = await puppeteer.launch({
    executablePath: "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
    headless: "new",
    args: ["--no-sandbox", "--disable-gpu", "--force-color-profile=srgb"]
  });
  const page = await browser.newPage();
  await page.setViewport({ width: 512, height: 512, deviceScaleFactor: 1 });
  for (const file of selected) {
    const svg = fs.readFileSync(path.join(svgDir, file), "utf8");
    const html = `<!doctype html><html><head><style>html,body{margin:0;padding:0;background:transparent}svg{display:block;width:512px;height:512px}</style></head><body>${svg}</body></html>`;
    await page.setContent(html, { waitUntil: "load" });
    const out = path.join(outDir, file.replace(/\.svg$/, ".png"));
    await page.screenshot({ path: out, omitBackground: true, clip: { x: 0, y: 0, width: 512, height: 512 } });
    console.log("rendered", file);
  }
  await browser.close();
})();
