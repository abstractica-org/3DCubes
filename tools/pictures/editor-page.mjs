// Chrome headless with one page, driven with real mouse and key events over its DevTools protocol (Node 22's own
// WebSocket, Playwright's chrome-headless-shell, no npm). Chrome draws in software here (SwiftShader).
import { spawn } from 'node:child_process';
import { readdirSync, writeFileSync } from 'node:fs';
import { homedir } from 'node:os';
import { join } from 'node:path';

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
export async function evaluate(expression) {
	const r = await cdp('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true }, session);
	if (r.exceptionDetails) throw new Error(expression + ': ' + JSON.stringify(r.exceptionDetails));
	return r.result.value;
}
export const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
export async function until(expression, what, ms = 60000) {
	const end = Date.now() + ms;
	while (Date.now() < end) {
		if (await evaluate(expression)) return;
		await sleep(200);
	}
	throw new Error('timed out waiting for ' + what);
}
export async function idle() {
	await sleep(100);
	await until('!window.editorTest.busy()', 'the click to be answered');
}
export async function picture(path) {
	const r = await cdp('Page.captureScreenshot', { format: 'png' }, session);
	writeFileSync(path, Buffer.from(r.data, 'base64'));
	console.log('saved', path);
}
// A real click at the middle of a part as it is drawn (its bounding box's centre, projected), or at the point of its
// box at the fractions `where` of its size.
export async function clickPart(name, shift = false, where = null) {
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
export async function key(k, code) {
	await cdp('Input.dispatchKeyEvent', { type: 'keyDown', key: k, code, windowsVirtualKeyCode: code === 'Delete' ? 46 : k.toUpperCase().charCodeAt(0) }, session);
	await cdp('Input.dispatchKeyEvent', { type: 'keyUp', key: k, code }, session);
	await idle();
}
// A real drag with the left button from the view's middle, dy pixels down (negative: up): OrbitControls turns the camera.
export async function drag(dy) {
	const x = 700, y = 450, steps = 20;
	await cdp('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button: 'left', buttons: 1, clickCount: 1 }, session);
	for (let i = 1; i <= steps; i++) {
		await cdp('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y: y + dy * i / steps, button: 'left', buttons: 1 }, session);
	}
	await cdp('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y: y + dy, button: 'left', buttons: 0, clickCount: 1 }, session);
	await sleep(200);
}

// Opens the editor's page and waits until it shows the structure.
export async function open(url) {
	await connect(wsUrl);
	const { targetId } = await cdp('Target.createTarget', { url: 'about:blank' });
	({ sessionId: session } = await cdp('Target.attachToTarget', { targetId, flatten: true }));
	await cdp('Emulation.setDeviceMetricsOverride', { width: 1400, height: 900, deviceScaleFactor: 1, mobile: false }, session);
	await cdp('Page.enable', {}, session);
	await cdp('Page.navigate', { url }, session);
	await until('window.editorReady === true', 'the structure to load', 120000);
}
export function close() {
	try { ws.close(); } catch (e) { /* closing anyway */ }
	chrome.kill();
}
// A real click on a control of the page.
export async function clickControl(id) {
	const at = await evaluate(`(() => { const r = document.getElementById(${JSON.stringify(id)}).getBoundingClientRect(); return [r.left + r.width / 2, r.top + r.height / 2]; })()`);
	for (const type of ['mousePressed', 'mouseReleased']) {
		await cdp('Input.dispatchMouseEvent', { type, x: at[0], y: at[1], button: 'left', clickCount: 1 }, session);
	}
	await idle();
}
export function expect(ok, what) {
	if (!ok) throw new Error('not as expected: ' + what);
	console.log('ok:', what);
}
