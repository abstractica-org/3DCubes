// Drives the editor's Add with a chosen part, headless, with real mouse and key events (as editor-clicks.mjs, whose
// harness this repeats), and saves two pictures. Start the editor on a copy of the small upright first:
//   cp tools/pictures/editor-add-parts-upright.txt /tmp/upright.txt
//   (from editor/) java ... EditorServer /tmp/upright.txt 7072
//   node tools/pictures/editor-add-parts.mjs [url] [out dir]
// default http://localhost:7072/ and docs/pictures/editor/. It picks the upright's top face, chooses "foot" and presses A
// (a foot on top, its holes looking down at the upright), zooms out to see it (the page frames only on load), joins the two fixed (shift-click, F) and checks the quick
// check finds nothing wrong (add-foot.png); then turns the camera to look from below, picks the foot near the hole over
// its far corner, chooses "bar", presses A (a bar hanging down from that hole), joins it to the foot, turns the camera
// back and saves add-against-foot.png. Then it checks that A on the focused part choice, and a press in the view after
// the length box had the keys, both leave the keys to the editor. It never saves the structure.
import { spawn } from 'node:child_process';
import { readdirSync, writeFileSync, mkdirSync } from 'node:fs';
import { homedir } from 'node:os';
import { join } from 'node:path';

const url = process.argv[2] || 'http://localhost:7072/';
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

try {
	await connect(wsUrl);
	const { targetId } = await cdp('Target.createTarget', { url: 'about:blank' });
	({ sessionId: session } = await cdp('Target.attachToTarget', { targetId, flatten: true }));
	await cdp('Emulation.setDeviceMetricsOverride', { width: 1400, height: 900, deviceScaleFactor: 1, mobile: false }, session);
	await cdp('Page.enable', {}, session);
	await cdp('Page.navigate', { url }, session);
	await until('window.editorReady === true', 'the structure to load', 120000);
	await evaluate("document.getElementById('help').classList.remove('open')"); // the help panel would cover parts the driver clicks
	const start = await partNames();
	console.log(start.length, 'parts');

	// the upright's top face: z = 16 * 5 + 24 = 104 mm
	await clickPart('upright', false, [0.5, 0.5, 1]);
	let p = await picked();
	expect(p && p.name === 'upright' && p.ray, 'a click on the top of the upright picks it: ' + JSON.stringify(p));
	await choose('foot');
	expect(await evaluate("document.getElementById('picked').textContent.includes('adds a foot')"), 'the hint names the foot: '
		+ await evaluate("document.getElementById('picked').textContent"));
	expect(await evaluate("document.getElementById('length').disabled"), 'a foot has no length');
	await key('a', 'KeyA');
	let now = await partNames();
	let added = now.filter((n) => !start.includes(n));
	expect(added.length === 1 && added[0] === 'foot 1', 'A adds a foot: ' + added);
	let box = await evaluate("window.editorTest.box('foot 1')");
	expect(near(box, [0, 0, 112, 56, 56, 128]), 'it sits on top, one joint above the upright (z 112 to 128): ' + box.map((v) => v.toFixed(1)));
	expect((await picked()).name === 'foot 1', 'the new foot is picked');

	await wheel(8); // the page frames the structure only when it loads: zoom out to see the foot
	await clickPart('upright', false, [0.5, 0.5, 0.5]);
	await clickPart('foot 1', true);
	expect((await picked()).name === 'upright' && (await evaluate('window.editorTest.second()') || {}).name === 'foot 1',
		'the upright picked, the foot shift-clicked: ' + JSON.stringify([await picked(), await evaluate('window.editorTest.second()')]));
	const before = await partNames();
	await key('f', 'KeyF');
	now = await partNames();
	expect(now.filter((n) => !before.includes(n)).every((n) => /^joint \d+: /.test(n)) && now.length > before.length, 'F joins the upright to the foot');
	let problems = await evaluate('window.editorTest.problems()');
	expect(problems.includes('nothing wrong'), 'and the check finds nothing wrong: ' + problems);
	await clickPart('foot 1', false, [0.8, 0.5, 1]);
	await picture('add-foot.png');

	// look from below: the foot's holes all face down
	await drag(-200);
	// its hole at (44, 12, 112): the fractions (44/56, 12/56, 0) of its box
	await clickPart('foot 1', false, [44 / 56, 12 / 56, 0]);
	p = await picked();
	expect(p && p.name === 'foot 1' && p.ray && p.ray[2] > 0, 'from below, a click on the foot picks it: ' + JSON.stringify(p));
	await choose('bar');
	await evaluate("document.getElementById('length').value = '4'");
	const beforeBar = await partNames();
	await key('a', 'KeyA');
	now = await partNames();
	added = now.filter((n) => !beforeBar.includes(n));
	expect(added.length === 1 && added[0] === 'bar 1', 'A adds a bar against the foot: ' + added);
	box = await evaluate("window.editorTest.box('bar 1')");
	expect(near(box, [32, 0, 32, 56, 24, 104]), 'it hangs down from the hole at (44, 12), its top one joint below the foot: '
		+ box.map((v) => v.toFixed(1)));
	await clickPart('foot 1', false, [0.5, 0.5, 0]);
	await clickPart('bar 1', true);
	const beforeJoin = await partNames();
	await key('f', 'KeyF');
	expect((await partNames()).length > beforeJoin.length, 'F joins the foot to the new bar');
	problems = await evaluate('window.editorTest.problems()');
	expect(problems.includes('nothing wrong'), 'and the check finds nothing wrong: ' + problems);
	await drag(200);
	await clickPart('bar 1', false, [0.5, 0.5, 0.5]);
	await picture('add-against-foot.png');

	// the keys come back to the editor without a change of choice (run 30's nits 4 and 5), after the pictures
	await evaluate("document.getElementById('partKind').focus()"); // the same part chosen again: no change event
	let beforeKeys = await partNames();
	await key('a', 'KeyA');
	expect(await evaluate("document.activeElement !== document.getElementById('partKind')"), 'A on the focused part choice gives the keys back');
	expect((await partNames()).length === beforeKeys.length + 1, 'and adds the part');
	await evaluate("document.getElementById('length').focus()");
	await clickPart('bar 1', false, [0.5, 0.5, 0.5]); // a real press in the view
	expect(await evaluate("document.activeElement !== document.getElementById('length')"), 'a press in the view takes the keys from the length box');
	beforeKeys = await partNames();
	await key('a', 'KeyA');
	expect((await partNames()).length === beforeKeys.length + 1, 'and A adds again');
	console.log('all steps as expected');
} finally {
	try { ws.close(); } catch (e) { /* closing anyway */ }
	chrome.kill();
}
