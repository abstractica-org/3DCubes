// Drives the editor's plates and print files headless, with real mouse and key events, and saves a picture after each
// step (as editor-clicks.mjs, whose harness this repeats). Start the editor on a copy of the small cross first:
//   cp tools/pictures/editor-plates-cross.txt /tmp/cross.txt
//   (from editor/) java ... EditorServer /tmp/cross.txt 7071
//   node tools/pictures/editor-plates.mjs [url] [out dir]
// default http://localhost:7071/ and docs/pictures/editor/. It presses C (choose plates) and checks every fixed joint is
// plated, picks a plate and removes it (Delete), picks a part of a joint and presses P (a stiffening plate where the
// plate was), checks the hint when a joint's part is picked and a bar shift-clicked, removes the stiffener by picking
// its plate (Delete: the joint stays), and presses Print files (into print/cross under the server's folder, ignored by
// git). The cross, not the printer stand: choosing plates for the whole stand takes a minute or two. It never saves.
import { spawn } from 'node:child_process';
import { readdirSync, writeFileSync, mkdirSync } from 'node:fs';
import { homedir } from 'node:os';
import { join } from 'node:path';

const url = process.argv[2] || 'http://localhost:7071/';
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
async function key(k, code, ms) {
	await cdp('Input.dispatchKeyEvent', { type: 'keyDown', key: k, code, windowsVirtualKeyCode: code === 'Delete' ? 46 : k.toUpperCase().charCodeAt(0) }, session);
	await cdp('Input.dispatchKeyEvent', { type: 'keyUp', key: k, code }, session);
	await sleep(100);
	await until('!window.editorTest.busy()', 'the click to be answered', ms || 60000);
}
const partNames = () => evaluate('window.editorTest.parts().map((p) => p.name)');
const picked = () => evaluate('window.editorTest.picked()');
function expect(ok, what) {
	if (!ok) throw new Error('not as expected: ' + what);
	console.log('ok:', what);
}


const plateParts = async () => (await partNames()).filter((n) => /^plate \d+: /.test(n));
const problems = () => evaluate('window.editorTest.problems()');
// Clicks each named part at its middle and the middles of its box's faces until it is the one picked; answers it or null.
const spots = [null, [0.5, 0.5, 0.97], [0.5, 0.5, 0.03], [0.5, 0.97, 0.5], [0.5, 0.03, 0.5], [0.97, 0.5, 0.5], [0.03, 0.5, 0.5]];
async function pickOneOf(names) {
	for (const n of names) {
		for (const where of spots) {
			await clickPart(n, false, where);
			const q = await picked();
			if (q && q.name === n) return n;
		}
	}
	return null;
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
	expect((await plateParts()).length === 0, 'the cross starts without flat plates');
	await picture('plates-0-bare.png');

	await key('c', 'KeyC', 600000);
	let text = await problems();
	const plates = await plateParts();
	expect(plates.length > 0 && text.startsWith('Choose plates: ') && text.includes('every fixed joint plated'),
		'C chooses plates (' + plates.length + ' plate parts): ' + text);
	await picture('plates-1-chosen.png');

	// the top plate: the plate (not a clicker) whose box is highest
	const tops = [];
	for (const n of plates.filter((n) => /Plate/.test(n) && !/clicker/.test(n))) tops.push([n, (await evaluate(`window.editorTest.box(${JSON.stringify(n)})`))[5]]);
	tops.sort((a, b) => b[1] - a[1]);
	const plate = await pickOneOf(tops.map((t) => t[0]));
	expect(plate, 'a click picks a plate: ' + plate);
	const k = plate.match(/^plate (\d+): /)[1];
	expect((await evaluate("document.getElementById('remove').textContent")) === 'Remove plate (Del)', 'the button says it removes the plate');
	await picture('plates-2-plate-picked.png');
	const beforeDelete = await partNames();
	await key('Delete', 'Delete');
	let now = await partNames();
	const plateCount = beforeDelete.filter((n) => n.startsWith('plate ' + k + ': ')).length;
	expect(now.length === beforeDelete.length - plateCount && !(await picked()), 'Delete removes plate ' + k + ' (' + plateCount
		+ ' parts) and the pick goes');
	await picture('plates-3-plate-removed.png');

	// a joint's own plate, then P: a stiffening plate where the flat plate was
	const joint = await pickOneOf(now.filter((n) => /^joint 0: square plate/.test(n)).concat(now.filter((n) => /^joint \d+: (square plate|double clicker)/.test(n))));
	expect(joint, 'a click picks a part of a joint: ' + joint);
	const j = joint.match(/^joint (\d+): /)[1];
	await clickPart('east', true, [0.9, 0.5, 0.5]);
	const hint = await evaluate('window.editorTest.picking()');
	expect(hint.includes('To join, pick a bar first'), 'with a joint\'s part picked, a shift-click on a bar gets the hint: ' + hint);
	// east stays the second part: P does not use it
	const beforeP = await partNames();
	await key('p', 'KeyP');
	now = await partNames();
	const stiffener = now.filter((n) => !beforeP.includes(n));
	text = await problems();
	expect(stiffener.length > 0 && stiffener.every((n) => n.startsWith('joint ' + j + ': ')) && text.includes('nothing wrong'),
		'P adds a stiffening plate to joint ' + j + ': ' + stiffener + ' / ' + text);
	await picture('plates-4-stiffened.png');

	const st = await pickOneOf(stiffener.filter((n) => /(long plate|corner) at /.test(n)));
	expect(st, 'a click picks the stiffening plate: ' + st);
	expect((await evaluate("document.getElementById('remove').textContent")) === 'Remove stiffener (Del)', 'the button says it removes the stiffener');
	const beforeSt = await partNames();
	await key('Delete', 'Delete');
	now = await partNames();
	expect(stiffener.every((n) => !now.includes(n)) && now.length === beforeSt.length - stiffener.length
		&& now.some((n) => n.startsWith('joint ' + j + ': double clicker')), 'Delete removes only the stiffener; joint ' + j + ' stays');

	await evaluate("document.getElementById('print').click()");
	await sleep(100);
	await until('!window.editorTest.busy()', 'the print files', 600000);
	const list = await evaluate('window.editorTest.list()');
	const m = list.match(/^Print files\n(\d+) STL files and parts.txt in (.*)(\nRemoved, from an earlier print[^\n]*)?$/);
	expect(m && +m[1] > 0 && /print\/cross$/.test(m[2]), 'Print files reports the folder and the STLs: ' + list.replace('\n', ' / '));
	await picture('plates-5-print-files.png');
	console.log('all steps as expected');
} finally {
	try { ws.close(); } catch (e) { /* closing anyway */ }
	chrome.kill();
}
