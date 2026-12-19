'use strict';
/**
 * Local worker wrapper selecting a specific tesseract.js-core WASM build
 * (e.g. non-SIMD tesseract-core-lstm) without modifying node_modules/.
 * Also enforces a hard network block inside the worker thread itself!
 */
const Module = require('module');
const http = require('http');
const https = require('https');
const net = require('net');
const { parentPort } = require('worker_threads');

const coreChoice = process.env.KATHIRMUNAI_TESS_CORE || 'tesseract-core-lstm';

// Block network inside worker thread too!
function deny(api, target) {
  const msg = `[WORKER NETWORK BLOCKED] ${api}: ${target}`;
  console.error(msg);
  throw new Error(msg);
}
globalThis.fetch = async (r) => deny('worker.fetch', typeof r === 'string' ? r : (r && r.url) || r);
http.request = (...a) => deny('worker.http.request', a[0]);
http.get = (...a) => deny('worker.http.get', a[0]);
https.request = (...a) => deny('worker.https.request', a[0]);
https.get = (...a) => deny('worker.https.get', a[0]);
net.Socket.prototype.connect = (...a) => deny('worker.net.connect', a[0]);

const origLoad = Module._load;
Module._load = function (request, parent, isMain) {
  if (
    process.env.KATHIRMUNAI_TESS_CORE &&
    (request === 'tesseract.js-core/tesseract-core-relaxedsimd-lstm' ||
      request === 'tesseract.js-core/tesseract-core-simd-lstm')
  ) {
    return origLoad.call(this, `tesseract.js-core/${process.env.KATHIRMUNAI_TESS_CORE}`, parent, isMain);
  }
  return origLoad.call(this, request, parent, isMain);
};

require('./node_modules/tesseract.js/src/worker-script/node/index.js');
