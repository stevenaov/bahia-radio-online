import { existsSync, mkdirSync, writeFileSync } from "node:fs";
import path from "node:path";

const BASE =
  "https://raw.githubusercontent.com/stevenaov/bahia-radio-online/main/web/public/images";
const ASSETS = ["hero-booth.jpg", "studio-mic.png"];
const OUT_DIR = path.join(process.cwd(), "public", "images");

mkdirSync(OUT_DIR, { recursive: true });

for (const name of ASSETS) {
  const dest = path.join(OUT_DIR, name);
  if (existsSync(dest)) continue;
  const res = await fetch(`${BASE}/${name}`);
  if (!res.ok) throw new Error(`Failed to fetch ${name}: ${res.status}`);
  const buf = Buffer.from(await res.arrayBuffer());
  writeFileSync(dest, buf);
}
