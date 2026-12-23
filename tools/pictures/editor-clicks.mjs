// Drives the editor's page headless, with real mouse and key events, and saves a picture after each step.
// Plain Node 22 (its built-in WebSocket) and Playwright's chrome-headless-shell, talking the DevTools protocol;
// no npm. Start the editor first (editor/README.md), then:
//   node tools/pictures/editor-clicks.mjs [url] [out dir]
// default http://localhost:7070/ and docs/pictures/editor/. It picks "bar z000", removes it and undoes that,
// then picks it again, adds a 4-long bar on the face picked (its outer side, y = 0), turns that about x and undoes
// the turn, shift-clicks the new bar and joins it to bar z000 (F), picks a part of that joint and removes the joint
// (Delete), undoes that, and asks for the parts list. It never saves (the structure file stays as it is). It fails
// loudly when the page does not do what was asked.
import { spawn } from 'node:child_process';
import { readdirSync, writeFileSync, mkdirSync } from 'node:fs';
import { homedir } from 'node:os';
import { join } from 'node:path';

const url = process.argv[2] || 'http://localhost:7070/';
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

	await clickPart('bar z000');
	let p = await picked();
	expect(p && p.name === 'bar z000' && p.ray, 'a click on bar z000 picks it: ' + JSON.stringify(p));
	await picture('clicks-1-picked.png');

	await key('Delete', 'Delete');
	let now = await partNames();
	expect(!now.includes('bar z000') && now.length < start.length, 'Delete removes bar z000 (' + now.length + ' parts left)');
	await picture('clicks-2-removed.png');

	await key('u', 'KeyU');
	now = await partNames();
	expect(now.length === start.length && now.includes('bar z000'), 'U undoes it: ' + now.length + ' parts');

	await clickPart('bar z000');
	p = await picked();
	expect(p && p.name === 'bar z000' && p.ray, 'a click picks bar z000 again: ' + JSON.stringify(p));
	await evaluate("document.getElementById('length').value = '4'");
	await key('a', 'KeyA');
	now = await partNames();
	const added = now.filter((n) => !start.includes(n));
	expect(added.length === 1 && added[0].startsWith('bar '), 'A adds one bar: ' + added);
	expect((await picked()).name === added[0], 'the new bar is picked');
	const box = await evaluate(`window.editorTest.box(${JSON.stringify(added[0])})`);
	expect(Math.abs(box[4] - -8) < 0.01 && Math.abs(box[1] - -(8 + 16 * 4 + 8)) < 0.01,
		'it sticks out of the front face (y from -80 to -8 mm): ' + box.map((v) => v.toFixed(1)));
	await picture('clicks-3-added.png');

	await key('x', 'KeyX');
	expect((await evaluate('window.editorTest.problems()')).startsWith('Check'), 'X turns it and the check answers: '
		+ await evaluate('window.editorTest.problems()'));
	await picture('clicks-4-turned.png');

	await key('u', 'KeyU');
	await clickPart('bar z000', false, [0.5, 0.5, 0.25]); // the new bar hides bar z000's middle
	await clickPart(added[0], true);
	const second = await evaluate('window.editorTest.second()');
	expect(second && second.name === added[0] && (await picked()).name === 'bar z000',
		'a shift-click on the new bar makes it the second part: ' + JSON.stringify(second));
	await picture('join-1-two-picked.png');
	const beforeJoin = await partNames();
	await key('f', 'KeyF');
	now = await partNames();
	const jointParts = now.filter((n) => !beforeJoin.includes(n));
	expect(jointParts.length > 1 && jointParts.every((n) => /^joint \d+: /.test(n)), 'F joins them: ' + jointParts);
	const problems = await evaluate('window.editorTest.problems()');
	expect(problems.includes('nothing wrong'), 'and the check finds nothing wrong: ' + problems);
	expect(!(await evaluate('window.editorTest.second()')), 'the second part is let go of once joined');
	await picture('join-2-joined.png');

	let jointPicked = null;
	// the joint lies in the 8 mm between the two bars: its plates show only at their edges, from above
	for (const n of jointParts.filter((n) => /plate/.test(n))) {
		await clickPart(n, false, [0.5, 0.5, 0.97]);
		const q = await picked();
		if (q && jointParts.includes(q.name)) { jointPicked = q.name; break; }
	}
	expect(jointPicked, 'a click picks one of the joint\'s parts: ' + jointPicked);
	await key('Delete', 'Delete');
	now = await partNames();
	expect(now.length === beforeJoin.length && jointParts.every((n) => !now.includes(n)), 'Delete on it removes the joint');
	expect(!(await picked()), 'and the pick goes with it');
	await key('u', 'KeyU');
	expect((await partNames()).length === beforeJoin.length + jointParts.length, 'U brings the joint back');

	// a joint that is not the last: the later joints are renumbered, so a part of the next joint takes the removed
	// part's name; the pick must not move to it
	let early = null;
	// a joint's plates lie in the 8 mm between two bars: try each plate at its middle and the middles of its box's faces
	const spots = [null, [0.5, 0.5, 0.97], [0.5, 0.5, 0.03], [0.5, 0.97, 0.5], [0.5, 0.03, 0.5], [0.97, 0.5, 0.5], [0.03, 0.5, 0.5]];
	const names = await partNames();
	// a plate whose name the next joint's part will take: joint i's "square plate on X" when joint i + 1 has one too
	const renamed = (n) => { const m = n.match(/^joint (\d+): (.*)$/); return m && names.includes('joint ' + (+m[1] + 1) + ': ' + m[2]); };
	search: for (const n of names.filter((n) => /^joint \d+: square plate/.test(n) && !jointParts.includes(n) && renamed(n))) {
		for (const where of spots) {
			await clickPart(n, false, where);
			const q = await picked();
			if (q && q.name === n) { early = n; break search; }
		}
	}
	expect(early, 'a click picks a plate of an earlier joint: ' + early);
	const count = (await partNames()).length;
	await key('Delete', 'Delete');
	expect((await partNames()).includes(early), 'after its joint goes, its name is a later joint\'s part\'s');
	expect((await partNames()).length < count && !(await picked()), 'Delete removes ' + early.split(':')[0]
		+ ' and the pick does not move to the renumbered joint: ' + JSON.stringify(await picked()));
	await key('u', 'KeyU');
	expect((await partNames()).length === count, 'U brings it back');

	await evaluate("document.getElementById('parts').click()");
	await idle();
	const list = await evaluate('window.editorTest.list()');
	expect(list.startsWith('Parts list') && list.includes('Cube4x1x1') && list.includes('Cube12x1x1'), 'the parts list: '
		+ list.split('\n').slice(0, 4).join(' / ') + ' ...');
	await picture('join-3-parts-list.png');
	console.log('all steps as expected');
} finally {
	try { ws.close(); } catch (e) { /* closing anyway */ }
	chrome.kill();
}
