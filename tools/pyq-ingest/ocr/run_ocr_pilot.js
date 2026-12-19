#!/usr/bin/env node
/**
 * Offline WebAssembly Tamil+English OCR runner for Kathirmunai (Node.js + tesseract.js 7.0.0).
 *
 * ZERO-NETWORK GUARANTEE:
 * Installs hard guards on globalThis.fetch, http, https, and net.Socket.prototype.connect
 * BEFORE loading tesseract.js. Any attempted connection is logged and immediately throws.
 */

'use strict';

const fs = require('fs');
const path = require('path');
const http = require('http');
const https = require('https');
const net = require('net');
const { pathToFileURL } = require('url');

// ---- 1. Install hard runtime network guard BEFORE loading tesseract.js ----
const networkAttempts = [];
function blockNetwork(api, detail) {
  const entry = { ts: new Date().toISOString(), api, detail: String(detail || '') };
  networkAttempts.push(entry);
  console.error(`[NETWORK BLOCKED] ${api}: ${entry.detail}`);
  throw new Error(`Runtime network access forbidden (${api}: ${entry.detail})`);
}

globalThis.fetch = async (resource) => {
  const url = typeof resource === 'string' ? resource : (resource && resource.url) || String(resource);
  // Allow only file:// if ever invoked; block all http/https/ws/data remote fetches
  if (!url.startsWith('file://')) {
    blockNetwork('globalThis.fetch', url);
  }
  throw new Error(`Unexpected fetch to file URL: ${url}`);
};

const origHttpRequest = http.request;
http.request = function (...args) {
  blockNetwork('http.request', args[0] && (args[0].href || args[0].hostname || args[0]));
  return origHttpRequest.apply(this, args);
};
http.get = function (...args) {
  blockNetwork('http.get', args[0] && (args[0].href || args[0].hostname || args[0]));
};

const origHttpsRequest = https.request;
https.request = function (...args) {
  blockNetwork('https.request', args[0] && (args[0].href || args[0].hostname || args[0]));
  return origHttpsRequest.apply(this, args);
};
https.get = function (...args) {
  blockNetwork('https.get', args[0] && (args[0].href || args[0].hostname || args[0]));
};

const origConnect = net.Socket.prototype.connect;
net.Socket.prototype.connect = function (...args) {
  const target = args[0];
  const desc = typeof target === 'object' ? `${target.host || ''}:${target.port || ''}` : String(target);
  blockNetwork('net.Socket.connect', desc);
  return origConnect.apply(this, args);
};

// ---- 2. Load tesseract.js strictly from local node_modules ----
const { createWorker } = require('tesseract.js');

const ROOT = path.resolve(__dirname, '..', '..', '..');
const SLUG = process.argv[2] || 'jr2023_tet';
const MAX_PAGE = process.argv[3] ? Number(process.argv[3]) : Infinity;
const PAGES_DIR = path.join(ROOT, 'data', 'raw', 'pages', SLUG);
const OUT_DIR = path.join(ROOT, 'data', 'raw', 'ocr', SLUG);
const TESSDATA_DIR = path.join(__dirname, 'tessdata');
const WORKER_PATH = path.join(__dirname, 'local_worker.js');
const CORE_PATH = path.join(__dirname, 'node_modules', 'tesseract.js-core');

function extractWordsFromBlocks(blocks) {
  const words = [];
  if (!Array.isArray(blocks)) return words;
  for (const b of blocks) {
    for (const p of (b.paragraphs || [])) {
      for (const l of (p.lines || [])) {
        for (const w of (l.words || [])) {
          words.push({
            text: w.text,
            confidence: w.confidence,
            bbox: w.bbox
          });
        }
      }
    }
  }
  return words;
}

async function main() {
  fs.mkdirSync(OUT_DIR, { recursive: true });
  const manifestPath = path.join(PAGES_DIR, 'pages_manifest.json');
  const manifest = JSON.parse(fs.readFileSync(manifestPath, 'utf8'));

  console.log(`[OCR] Starting offline WASM pilot for ${manifest.source_pdf} (${manifest.page_count} pages, ${manifest.total_images} images)`);
  console.log(`[OCR] langPath  : ${TESSDATA_DIR}`);
  console.log(`[OCR] workerPath: ${WORKER_PATH}`);
  console.log(`[OCR] corePath  : ${CORE_PATH}`);

  // Verify local files exist before creating worker
  for (const req of [
    path.join(TESSDATA_DIR, 'tam.traineddata'),
    path.join(TESSDATA_DIR, 'eng.traineddata'),
    WORKER_PATH,
    CORE_PATH
  ]) {
    if (!fs.existsSync(req)) {
      throw new Error(`Missing required local OCR asset: ${req}`);
    }
  }

  const worker = await createWorker('tam+eng', 1, {
    langPath: TESSDATA_DIR,
    workerPath: WORKER_PATH,
    corePath: CORE_PATH,
    cacheMethod: 'none',
    gzip: false,
    workerBlobURL: false,
    logger: (m) => {
      if (m.status === 'loading language traineddata' || m.status === 'initializing api') {
        console.log(`  [worker] ${m.status} (${Math.round((m.progress || 0) * 100)}%)`);
      }
    }
  });

  const summary = {
    source_pdf: manifest.source_pdf,
    slug: SLUG,
    languages: 'tam+eng',
    started_at: new Date().toISOString(),
    pages: [],
    network_attempts: networkAttempts,
  };

  let totalDurationMs = 0;
  let allConfidences = [];

  const targetPages = manifest.pages.filter((p) => p.page <= MAX_PAGE);
  for (const p of targetPages) {
    const pageStart = Date.now();
    const fragTexts = [];
    const fragWords = [];
    const fragMeta = [];

    for (const f of p.fragments) {
      const imgPath = path.join(PAGES_DIR, f.file);
      const supportedExt = ['.jpg', '.jpeg', '.png', '.bmp', '.pbm', '.webp'].includes(f.ext);
      if (!supportedExt) {
        console.warn(`  [SKIP] Page ${p.page} fragment ${f.file}: unsupported format (${f.ext})`);
        fragMeta.push({ file: f.file, skipped: true, reason: `unsupported_ext:${f.ext}` });
        continue;
      }
      const fStart = Date.now();
      const result = await worker.recognize(imgPath, {}, { text: true, blocks: true });
      const fMs = Date.now() - fStart;
      const text = (result.data && result.data.text) || '';
      const words = extractWordsFromBlocks(result.data && result.data.blocks);
      const pageConf = (result.data && typeof result.data.confidence === 'number')
        ? result.data.confidence
        : (words.length ? words.reduce((a, w) => a + w.confidence, 0) / words.length : 0);

      fragTexts.push(text.trim());
      fragWords.push(...words);
      fragMeta.push({
        file: f.file,
        duration_ms: fMs,
        confidence: Number(pageConf.toFixed(2)),
        word_count: words.length,
        char_count: text.length,
      });
    }

    const pageMs = Date.now() - pageStart;
    totalDurationMs += pageMs;
    const mergedText = fragTexts.join('\n\n');
    const avgConf = fragWords.length
      ? fragWords.reduce((a, w) => a + w.confidence, 0) / fragWords.length
      : (fragMeta.length && fragMeta[0].confidence ? fragMeta[0].confidence : 0);
    if (fragWords.length > 0 || avgConf > 0) allConfidences.push(avgConf);

    const txtFile = `page_${String(p.page).padStart(2, '0')}.txt`;
    const jsonFile = `page_${String(p.page).padStart(2, '0')}.json`;
    fs.writeFileSync(path.join(OUT_DIR, txtFile), mergedText, 'utf8');
    fs.writeFileSync(path.join(OUT_DIR, jsonFile), JSON.stringify({
      page: p.page,
      duration_ms: pageMs,
      avg_confidence: Number(avgConf.toFixed(2)),
      word_count: fragWords.length,
      fragments: fragMeta,
      text: mergedText,
      words: fragWords,
    }, null, 2), 'utf8');

    summary.pages.push({
      page: p.page,
      duration_ms: pageMs,
      avg_confidence: Number(avgConf.toFixed(2)),
      word_count: fragWords.length,
      char_count: mergedText.length,
      fragments: fragMeta,
    });
    console.log(`Page ${String(p.page).padStart(2, '0')}: ${(pageMs / 1000).toFixed(2)}s | conf=${avgConf.toFixed(1)}% | words=${fragWords.length} | frags=${p.fragments.length}`);
  }

  await worker.terminate();

  summary.finished_at = new Date().toISOString();
  summary.total_duration_ms = totalDurationMs;
  summary.avg_duration_per_page_ms = targetPages.length ? Math.round(totalDurationMs / targetPages.length) : 0;
  summary.overall_avg_confidence = allConfidences.length
    ? Number((allConfidences.reduce((a, b) => a + b, 0) / allConfidences.length).toFixed(2))
    : 0;
  summary.network_attempts = networkAttempts;
  summary.zero_network_verified = networkAttempts.length === 0;

  fs.writeFileSync(path.join(OUT_DIR, 'ocr_summary.json'), JSON.stringify(summary, null, 2), 'utf8');
  console.log(`\n[OCR] Complete in ${(totalDurationMs / 1000).toFixed(2)}s (avg ${(summary.avg_duration_per_page_ms / 1000).toFixed(2)}s/page)`);
  console.log(`[OCR] Overall average confidence: ${summary.overall_avg_confidence}%`);
  console.log(`[OCR] Runtime network attempts  : ${networkAttempts.length} (zero_network_verified=${summary.zero_network_verified})`);

  if (networkAttempts.length > 0) {
    process.exit(2);
  }
}

main().catch((err) => {
  console.error('[OCR FAILED]', err);
  process.exit(1);
});
