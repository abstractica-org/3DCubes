// Drives the editor on a new structure, headless, with real mouse and key events (the harness of editor-add-parts.mjs,
// repeated), and saves two pictures. Start the editor on a file that is not there yet:
//   rm -f /tmp/new-stand.txt
//   (from editor/) java ... EditorServer /tmp/new-stand.txt 7075
//   node tools/pictures/editor-new.mjs [url] [out dir] [file]
// default http://localhost:7075/, docs/pictures/editor/ and /tmp/new-stand.txt. It checks the page says the structure is
// empty, presses A (a 3-long bar in the first cell, the camera turned to it: new-1-first-bar.png), clicks the bar's top
// face and presses A again (a second bar standing on it: new-2-second-bar.png), then Ctrl+S, and checks the file is
// written with the two bars.
import { spawn } from 'node:child_process';
import { readdirSync, writeFileSync, mkdirSync, readFileSync, existsSync } from 'node:fs';
import { homedir } from 'node:os';
import { join } from 'node:path';

const url = process.argv[2] || 'http://localhost:7075/';
const out = process.argv[3] || 'docs/pictures/editor';
mkdirSync(out, { recursive: true });

const cache = join(homedir(), '.cache/ms-playwright');
const shellDir = readdirSync(cache).filter((d) => d.startsWith('chromium_headless_shell-')).sort().pop();
const shell = join(cache, shellDir, 'chrome-headless-shell-linux64', 'chrome-headless-shell');
const chrome = spawn(shell, ['--remote-debugging-port=0', '--use-angle=swiftshader', '--enable-unsafe-swiftshader',
	'--window-size=1400,900', '--no-sandbox', 'about:blank'], { stdio: ['ignore', 'ignore', 'pipe'] });
const wsUrl = await new Promise((resolve, reject) => {
	let text = '';
	chrome.stderr.on('data', (d) => {
		text += d;
		const m = text.match(/DevTools listening on (ws:\/\/\S+)/);
		if (m) resolve(m[1]);
	});
	setTimeout(() => reject(new Error('chrome did not start: ' + text)), 15000);
});

let ws;
let nextId = 1;
const waiting = new Map();
function connect(u) {
	return new Promise((resolve) => {
		ws = new WebSocket(u);
		ws.onopen = resolve;
		ws.onmessage = (m) => {
			const msg = JSON.parse(m.data);
			if (msg.id && waiting.has(msg.id)) {
				const { resolve: ok, reject } = waiting.get(msg.id);
				waiting.delete(msg.id);
				msg.error ? reject(new Error(JSON.stringify(msg.error))) : ok(msg.result);
			}
		};
	});
}
function cdp(method, params = {}, sessionId) {
	const id = nextId++;
	ws.send(JSON.stringify({ id, method, params, sessionId }));
	return new Promise((resolve, reject) => waiting.set(id, { resolve, reject }));
}

let session;
async function evaluate(expression) {
	const r = await cdp('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true }, session);
	if (r.exceptionDetails) throw new Error(expression + ': ' + JSON.stringify(r.exceptionDetails));
	return r.result.value;
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
async function until(expression, what, ms = 60000) {
	const end = Date.now() + ms;
	while (Date.now() < end) {
		if (await evaluate(expression)) return;
		await sleep(200);
	}
	throw new Error('timed out waiting for ' + what);
}
async function idle() {
	await sleep(100);
	await until('!window.editorTest.busy()', 'the click to be answered');
}
async function picture(name) {
	const r = await cdp('Page.captureScreenshot', { format: 'png' }, session);
	writeFileSync(join(out, name), Buffer.from(r.data, 'base64'));
	console.log('saved', join(out, name));
}
// A real click at the middle of a part as it is drawn (its bounding box's centre, projected), or at the point of its
// box at the fractions `where` of its size.
async function clickPart(name, shift = false, where = null) {
	const at = await evaluate(`(() => {
		const p = window.editorTest.parts().find((q) => q.name === ${JSON.stringify(name)});
		if (!p) return null;
		const v = window.editorTest.screenPoint(p.name, ${JSON.stringify(where)});
		return v;
	})()`);
	if (!at) throw new Error('no part ' + name + ' to click');
	for (const type of ['mousePressed', 'mouseReleased']) {
		await cdp('Input.dispatchMouseEvent', { type, x: at[0], y: at[1], button: 'left', clickCount: 1, modifiers: shift ? 8 : 0 }, session);
	}
	await sleep(100);
}
async function key(k, code) {
	await cdp('Input.dispatchKeyEvent', { type: 'keyDown', key: k, code, windowsVirtualKeyCode: code === 'Delete' ? 46 : k.toUpperCase().charCodeAt(0) }, session);
	await cdp('Input.dispatchKeyEvent', { type: 'keyUp', key: k, code }, session);
	await idle();
}
// A real drag with the left button from the view's middle, dy pixels down (negative: up): OrbitControls turns the camera.
async function drag(dy) {
	const x = 700, y = 450, steps = 20;
	await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button: 'left', buttons: 1, clickCount: 1 }, session);
	for (let i = 1; i <= steps; i++) {
		await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y: y + dy * i / steps, button: 'left', buttons: 1 }, session);
	}
	await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y: y + dy, button: 'left', buttons: 0, clickCount: 1 }, session);
	await sleep(200);
}
// Real mouse wheel turns (down: zoom out) over the view's middle.
async function wheel(notches) {
	for (let i = 0; i < notches; i++) {
		await cdp('Input.dispatchMouseEvent', { type: 'mouseWheel', x: 700, y: 450, deltaX: 0, deltaY: 100 }, session);
	}
	await sleep(200);
}
async function choose(kind) { // the part choice beside the length box, focused as a user's pick leaves it; the next click in the view must take the focus back, or the keys go to the select
	await evaluate(`(() => { const s = document.getElementById('partKind'); s.focus(); s.value = ${JSON.stringify(kind)}; s.dispatchEvent(new Event('change')); })()`);
}
const near = (a, b) => a.every((v, i) => Math.abs(v - b[i]) < 0.01);
const partNames = () => evaluate('window.editorTest.parts().map((p) => p.name)');
const picked = () => evaluate('window.editorTest.picked()');
function expect(ok, what) {
	if (!ok) throw new Error('not as expected: ' + what);
	console.log('ok:', what);
}

const file = process.argv[4] || '/tmp/new-stand.txt';
const inView = (p) => p && p[0] > 0 && p[0] < 1400 && p[1] > 0 && p[1] < 900;

try {
	await connect(wsUrl);
	const { targetId } = await cdp('Target.createTarget', { url: 'about:blank' });
	({ sessionId: session } = await cdp('Target.attachToTarget', { targetId, flatten: true }));
	await cdp('Emulation.setDeviceMetricsOverride', { width: 1400, height: 900, deviceScaleFactor: 1, mobile: false }, session);
	await cdp('Page.enable', {}, session);
	await cdp('Page.navigate', { url }, session);
	await until('window.editorReady === true', 'the structure to load', 120000);
	expect((await partNames()).length === 0, 'the new structure has no parts');
	expect(!existsSync(file), 'and no file yet');
	const hint = await evaluate("document.getElementById('picked').textContent");
	expect(hint === 'An empty structure. Choose bar, brace or foot at the top, then press A to add the first bar.', 'the page says so: ' + hint);
	const helpOpen = () => evaluate("document.getElementById('help').classList.contains('open')");
	expect(await helpOpen(), 'the help is open on a first visit');
	await key('h', 'KeyH');
	expect(!(await helpOpen()), 'H hides it');
	await key('h', 'KeyH');
	expect(await helpOpen(), 'and shows it again');
	await evaluate("document.getElementById('helpClose').click()");
	expect(!(await helpOpen()), 'Hide hides it');
	expect(!(await evaluate("document.getElementById('add').disabled")), 'Add is enabled with nothing picked');

	await key('a', 'KeyA');
	expect(JSON.stringify(await partNames()) === '["bar 1"]', 'A adds the first bar');
	expect((await picked())?.name === 'bar 1', 'and picks it');
	const ends = [await evaluate("window.editorTest.screenPoint('bar 1', [0, 0.5, 0.5])"), await evaluate("window.editorTest.screenPoint('bar 1', [1, 0.5, 0.5])")];
	expect(ends.every(inView), 'the camera turned to it: both ends in view ' + JSON.stringify(ends));
	await picture('new-1-first-bar.png');

	await clickPart('bar 1', false, [0.5, 0.5, 1]); // its top face
	await key('a', 'KeyA');
	expect(JSON.stringify((await partNames()).sort()) === '["bar 1","bar 2"]', 'A against its top face adds a second bar');
	await picture('new-2-second-bar.png');

	await cdp('Input.dispatchKeyEvent', { type: 'keyDown', key: 's', code: 'KeyS', modifiers: 2, windowsVirtualKeyCode: 83 }, session);
	await cdp('Input.dispatchKeyEvent', { type: 'keyUp', key: 's', code: 'KeyS', modifiers: 2 }, session);
	await idle();
	const saved = existsSync(file) ? readFileSync(file, 'utf8') : '';
	expect(/bar 1/.test(saved) && /bar 2/.test(saved), 'Ctrl+S writes the new file with both bars');
	console.log('all steps as expected');
} finally {
	try { ws.close(); } catch (e) { /* closing anyway */ }
	chrome.kill();
}
