#!/usr/bin/env node
// Generate the app's games.json from upstream's app/lib/games.ts.
// Usage: node scripts/gen-games-json.mjs <games.ts> <out.json> [excluded-slug ...]
// Uses Node's built-in TypeScript type stripping (Node 22.13+), then imports the result.
import { readFileSync, writeFileSync } from 'node:fs';
import { stripTypeScriptTypes } from 'node:module';

const [tsPath, outPath, ...excluded] = process.argv.slice(2);
if (!tsPath || !outPath) {
  console.error('usage: gen-games-json.mjs <games.ts> <out.json> [excluded-slug ...]');
  process.exit(2);
}

const js = stripTypeScriptTypes(readFileSync(tsPath, 'utf8'))
  // allGames is module-private upstream; expose it so hidden games can be reported.
  + '\nexport const __allGames = allGames;\n';
const mod = await import('data:text/javascript;base64,' + Buffer.from(js).toString('base64'));

const all = mod.__allGames;
if (!Array.isArray(all) || all.length === 0) throw new Error('no games found in ' + tsPath);

const skip = new Set(excluded);
const included = all.filter((g) => !g.hidden && !skip.has(g.slug));
const out = included.map((g) => ({
  slug: g.slug,
  name: g.name,
  tagline: g.tagline,
  description: g.description,
  controls: g.controls,
  needs: g.needs ?? null,
  addedAt: g.addedAt,
}));

writeFileSync(outPath, JSON.stringify(out, null, 2) + '\n');
// stdout: included slugs, one per line (consumed by sync-games.sh)
for (const g of out) console.log(g.slug);
const left = all.filter((g) => g.hidden || skip.has(g.slug)).map((g) => g.slug + (g.hidden ? ' (hidden upstream)' : ' (excluded)'));
if (left.length) console.error('Left out: ' + left.join(', '));
