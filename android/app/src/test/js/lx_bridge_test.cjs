// Synthetic fixtures only; does not import or execute third-party scripts or make network requests.
'use strict';
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const { createContext, runInContext } = require('node:vm');
const assert = require('node:assert/strict');

const bridge = readFileSync(join(__dirname, '../../main/assets/toki_lx_bridge.js'), 'utf8');
const instance = () => {
  const vm = createContext(Object.create(null), { microtaskMode: 'afterEvaluate' });
  const exec = source => runInContext(source, vm, { timeout: 2000 });
  exec(bridge);
  exec('__toki.setup(\'{"name":"Synthetic source"}\')');
  return { exec, poll: () => JSON.parse(exec('__toki.poll()')) };
};

let { exec, poll } = instance();
exec(`
  lx.on(lx.EVENT_NAMES.request, ({source,action,info}) => new Promise((resolve,reject) => {
    if (source !== 'wy' || action !== 'musicUrl' || info.musicInfo.songmid !== '123') return reject();
    lx.request('https://api.example.com/resolve', {method:'POST', body:{id:info.musicInfo.songmid}},
      (error, response, body) => error ? reject(error) : resolve(response.statusCode === 200 && body.audio));
  }));
  lx.send(lx.EVENT_NAMES.inited, {sources:{
    wy:{name:'NetEase', type:'music', actions:['musicUrl'], qualitys:['128k','128k','unknown']},
    tx:{name:'QQ', type:'music', actions:['lyrics'], qualitys:['128k']},
    kg:{name:'Other', type:'music', actions:['musicUrl'], qualitys:['128k']}
  }});
`);
assert.deepEqual(poll().supported, {wy:['128k']});
exec('__toki.begin(\'{"source":"wy","action":"musicUrl","info":{"type":"128k","musicInfo":{"songmid":"123"}}}\')');
assert.deepEqual(poll().requests, [{id:1,url:'https://api.example.com/resolve',options:{method:'POST',body:{id:'123'}}}]);
exec('__toki.reply(1, \'{"statusCode":200,"body":{"audio":"https://cdn.example.com/test.mp3"}}\')');
assert.equal(poll().result, 'https://cdn.example.com/test.mp3');
assert.deepEqual(poll().requests, []);
assert.equal(exec('typeof process'), 'undefined');
assert.equal(exec('typeof require'), 'undefined');

({ exec, poll } = instance());
exec(`lx.on(lx.EVENT_NAMES.request, () => { for (let i = 0; i < 8; i++) lx.request('https://example.com', {}, () => {}); });`);
exec("__toki.begin('{}')");
assert.equal(poll().failure, true);

({ exec, poll } = instance());
exec(`lx.on(lx.EVENT_NAMES.request, () => 'https://cdn.example.com/test.flac');`);
exec("__toki.begin('{}')");
assert.equal(poll().result, 'https://cdn.example.com/test.flac');

console.log('LX bridge: passed synthetic capabilities, asynchronous HTTP callback, limits, direct response');

// Simulated source import: fixture is a local file; all requests are intercepted by
// the harness and answered with data only. The reserved .invalid domain is never opened.
const fixture = readFileSync(join(__dirname, 'lx_synthetic_fixture.js'), 'utf8');
for (const source of ['wy', 'tx']) {
  ({ exec, poll } = instance());
  exec(fixture);
  const installed = poll();
  assert.equal(installed.initialized, true);
  assert.deepEqual(installed.supported, {wy:['128k'], tx:['320k']});
  assert.deepEqual(installed.requests, []); // validation is offline
  const payload = {source, action:'musicUrl', info:{type:source === 'wy' ? '128k' : '320k', musicInfo:{songmid:'fixture-1'}}};
  exec(`__toki.begin(${JSON.stringify(JSON.stringify(payload))})`);
  const request = poll().requests;
  assert.equal(request.length, 1);
  assert.deepEqual(request[0], {id:1,url:'https://api.example.invalid/fixture',options:{method:'POST',body:{id:'fixture-1'}}});
  exec('__toki.reply(1, \'{"statusCode":200,"body":{"fixture":"https://api.example.invalid/metadata"}}\')');
  assert.equal(poll().result, 'https://api.example.invalid/metadata');
  // Reopening a source must not retain its previous result, pending requests or capabilities.
  ({ exec, poll } = instance()); exec(fixture);
  assert.equal(poll().result, undefined);
  exec(`__toki.begin(${JSON.stringify(JSON.stringify(payload))})`);
  assert.equal(poll().requests.length, 1);
  exec("__toki.reply(1, 'null')");
  assert.equal(poll().failure, true);
  ({ exec, poll } = instance()); exec(fixture);
  exec(`__toki.begin(${JSON.stringify(JSON.stringify(payload))})`);
  poll();
  exec('__toki.reply(1, \'{"statusCode":200,"body":{}}\')');
  assert.equal(poll().failure, true);
}
console.log('LX synthetic source: passed offline import, both provider envelopes, direct dummy result, restart, network error and empty response');
