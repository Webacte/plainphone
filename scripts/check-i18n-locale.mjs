#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
//
// Verify a locale against English: missing/extra keys, empty strings, em dashes,
// placeholder names. Resolves packages/i18n topic spreads without a TS runtime.
// Optionally compares Android values-<locale> string/plurals names.
//
// Usage:
//   node scripts/check-i18n-locale.mjs fr
//   node scripts/check-i18n-locale.mjs de --android-only
//   node scripts/check-i18n-locale.mjs fr --js-only

import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const locale = process.argv[2];
const jsOnly = process.argv.includes("--js-only");
const androidOnly = process.argv.includes("--android-only");

if (!locale || locale.startsWith("-")) {
  console.error("Usage: node scripts/check-i18n-locale.mjs <locale> [--js-only|--android-only]");
  process.exit(2);
}

const problems = [];

function unquote(s) {
  return s.replace(/\\"/g, '"').replace(/\\n/g, "\n");
}

function localConsts(text) {
  const consts = new Map();
  for (const m of text.matchAll(/\bconst\s+(\w+)\s*=\s*"((?:\\.|[^"\\])*)"/g)) {
    consts.set(m[1], unquote(m[2]));
  }
  // Simple templates: `Takes effect ${nextOnline}` with const parts already known.
  for (const m of text.matchAll(/\bconst\s+(\w+)\s*=\s*`([^`]*)`/g)) {
    let value = m[2];
    value = value.replace(/\$\{(\w+)\}/g, (_, name) => (consts.has(name) ? consts.get(name) : `{${name}}`));
    consts.set(m[1], value);
  }
  return consts;
}

function expandTemplate(body, consts) {
  return body.replace(/\$\{(\w+)\}/g, (_, name) => (consts.has(name) ? consts.get(name) : `{${name}}`));
}

function quotedEntries(text, consts = new Map()) {
  const map = new Map();
  for (const m of text.matchAll(/"([^"]+)":\s*"((?:\\.|[^"\\])*)"/g)) {
    map.set(m[1], unquote(m[2]));
  }
  for (const m of text.matchAll(/"([^"]+)":\s*`([^`]*)`/g)) {
    map.set(m[1], expandTemplate(m[2], consts));
  }
  for (const m of text.matchAll(/"([^"]+)":\s*([A-Za-z_]\w*)\s*,/g)) {
    if (consts.has(m[2])) map.set(m[1], consts.get(m[2]));
  }
  return map;
}

/** Merge every exported object literal in a topic file (en/da/sv/… variants). */
function loadTopicFile(file, exportSuffix) {
  const text = fs.readFileSync(file, "utf8");
  // Prefer the export that ends with the locale suffix, e.g. ageEn / ageDe.
  const re = new RegExp(
    `export const (\\w+${exportSuffix})\\s*=\\s*\\{([\\s\\S]*?)\\n\\};`,
    "g",
  );
  const map = new Map();
  let matched = false;
  for (const m of text.matchAll(re)) {
    matched = true;
    for (const [k, v] of quotedEntries(m[2])) map.set(k, v);
  }
  if (!matched) {
    // Single-locale files (anti-abuse etc. may export several); take all quoted keys.
    for (const [k, v] of quotedEntries(text)) map.set(k, v);
  }
  return map;
}

function loadI18nCatalogue(code) {
  const main = path.join(root, `packages/i18n/src/${code}.ts`);
  if (!fs.existsSync(main)) return null;
  const text = fs.readFileSync(main, "utf8");
  const suffix = code[0].toUpperCase() + code.slice(1);
  const map = new Map();
  const consts = localConsts(text);

  // Follow `import { fooEn } from "./age"` style topic imports.
  for (const m of text.matchAll(/import\s*\{([^}]+)\}\s*from\s*"\.\/([^"]+)"/g)) {
    const topicPath = path.join(root, "packages/i18n/src", `${m[2]}.ts`);
    if (!fs.existsSync(topicPath)) continue;
    const topic = loadTopicFile(topicPath, suffix);
    for (const [k, v] of topic) map.set(k, v);
  }

  // Main catalogue object overrides / adds keys (string literals and const refs).
  const body = text.match(/export const \w+\s*(?::\s*\w+)?\s*=\s*\{([\s\S]*)\n\};?\s*$/);
  if (body) {
    for (const [k, v] of quotedEntries(body[1], consts)) map.set(k, v);
  } else {
    for (const [k, v] of quotedEntries(text, consts)) map.set(k, v);
  }
  return Object.fromEntries(map);
}

function loadAppCatalogue(code) {
  const file = path.join(root, `parent-app/src/i18n/app-${code}.ts`);
  if (!fs.existsSync(file)) return null;
  return Object.fromEntries(quotedEntries(fs.readFileSync(file, "utf8")));
}

function placeholders(s) {
  return [...String(s).matchAll(/\{(\w+)\}/g)].map((m) => m[1]).sort();
}

function checkObjects(en, loc, label) {
  if (!en) {
    problems.push(`${label}: could not load English catalogue`);
    return;
  }
  if (!loc) {
    problems.push(`${label}: missing catalogue`);
    return;
  }
  const enKeys = Object.keys(en).sort();
  const locKeys = Object.keys(loc).sort();
  for (const key of enKeys) if (!(key in loc)) problems.push(`${label}: missing key ${key}`);
  for (const key of locKeys) if (!(key in en)) problems.push(`${label}: extra key ${key}`);
  for (const key of enKeys) {
    if (!(key in loc)) continue;
    const value = loc[key];
    if (typeof value !== "string" || !value.trim()) problems.push(`${label}: empty ${key}`);
    if (typeof value === "string" && value.includes("—")) problems.push(`${label}: em dash in ${key}`);
    if (typeof value === "string" && typeof en[key] === "string") {
      const pe = placeholders(en[key]).join(",");
      const pl = placeholders(value).join(",");
      if (pe !== pl) problems.push(`${label}: placeholders ${key}: en={${pe}} loc={${pl}}`);
    }
  }
}

function androidStringNames(dir) {
  const names = new Set();
  if (!fs.existsSync(dir)) return names;
  for (const name of fs.readdirSync(dir)) {
    if (!name.startsWith("strings") || !name.endsWith(".xml")) continue;
    const text = fs.readFileSync(path.join(dir, name), "utf8");
    for (const m of text.matchAll(/<(?:string|plurals)\s+name="([^"]+)"([^>]*)>/g)) {
      // Skip brand / fixed identifiers that locales intentionally omit.
      if (/\btranslatable\s*=\s*"false"/.test(m[2])) continue;
      names.add(m[1]);
    }
  }
  return names;
}

function checkAndroid(loc) {
  const base = path.join(root, "android/app/src/main/res/values");
  const other = path.join(root, `android/app/src/main/res/values-${loc}`);
  const en = androidStringNames(base);
  const fr = androidStringNames(other);
  if (!fs.existsSync(other)) {
    problems.push(`android: missing values-${loc}/`);
    return;
  }
  for (const n of en) if (!fr.has(n)) problems.push(`android: missing string/plurals ${n}`);
  for (const n of fr) if (!en.has(n)) problems.push(`android: extra string/plurals ${n}`);
}

if (!androidOnly) {
  const en = loadI18nCatalogue("en");
  const loc = loadI18nCatalogue(locale);
  if (!loc) problems.push(`@plainphone/i18n/${locale}: missing file packages/i18n/src/${locale}.ts`);
  else checkObjects(en, loc, `@plainphone/i18n/${locale}`);

  const appEn = loadAppCatalogue("en");
  const appLoc = loadAppCatalogue(locale);
  if (!appLoc) problems.push(`parent-app app-${locale}: missing file parent-app/src/i18n/app-${locale}.ts`);
  else checkObjects(appEn, appLoc, `parent-app app-${locale}`);
}

if (!jsOnly) checkAndroid(locale);

if (problems.length) {
  console.error(`${problems.length} problem(s) for locale "${locale}":`);
  for (const p of problems.slice(0, 200)) console.error(" -", p);
  if (problems.length > 200) console.error(` ... and ${problems.length - 200} more`);
  process.exit(1);
}

console.log(
  `OK: locale "${locale}" matches English keys/placeholders` +
    (jsOnly ? " (JS only)" : androidOnly ? " (Android only)" : ""),
);
