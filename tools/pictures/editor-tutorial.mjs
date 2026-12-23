// Takes the editor's tutorial headless, with real mouse and key events, and saves two pictures. Start the editor first on
// a small structure (from editor/): java ... EditorServer /tmp/cross.txt 7071 (a copy of editor-plates-cross.txt), then
//   node tools/pictures/editor-tutorial.mjs [url] [out dir]
// It checks that each step comes only when the one before is done, that a practice structure cannot be saved, and that
// the user's own structure comes back as it was.
import { mkdirSync } from 'node:fs';
import { join } from 'node:path';
import { open, close, evaluate, expect, key, drag, clickPart, clickControl, picture, idle } from './editor-page.mjs';

const url = process.argv[2] || 'http://localhost:7071/';
const out = process.argv[3] || 'docs/pictures/editor';
mkdirSync(out, { recursive: true });
const own = async () => (await fetch(new URL('api/structure', url))).text();
const step = async (n, what) => expect(await evaluate('window.editorTest.tutorialStep()') === n - 1, `step ${n}: ${what}`);
const text = () => evaluate("document.getElementById('tutorialText').textContent");
const disabled = (id) => evaluate(`document.getElementById('${id}').disabled`);
const names = () => evaluate('window.editorTest.parts().map((p) => p.name)');

try {
	const before = await own();
	await open(url);
	const mine = await names();
	expect(mine.length > 0, 'the own structure is shown first: ' + mine.length + ' parts');
	await clickControl('tutorialStart2');
	await step(1, 'the help panel\'s button starts it');
	expect((await names()).length === 0, 'on an empty practice structure');
	expect(!(await evaluate("document.getElementById('help').classList.contains('open')")), 'with the help out of the way');
	expect(await disabled('save') && await disabled('print'), 'Save and Print files are off');
	const refused = await fetch(new URL('api/save', url), { method: 'POST' });
	expect(refused.status === 400, 'and the server refuses to save: ' + (await refused.json()).error);
	await evaluate("(() => { const l = document.getElementById('length'); l.value = 5; l.dispatchEvent(new Event('input')); })()");

	await key('a', 'KeyA');
	await step(2, 'the first bar is there');
	await clickPart('bar 1', false, [0.1, 0.5, 1]);
	await step(2, 'a click is not turning the view');
	await drag(60);
	await step(3, 'the view was turned');
	await clickPart('bar 1', false, [0.1, 0.5, 1]);
	expect(/Now press A/.test(await text()), 'the text follows the pick: ' + await text());
	await picture(join(out, 'tutorial-1-second-bar.png'));
	await key('a', 'KeyA');
	await step(4, 'the second bar is there');
	await key('x', 'KeyX');
	await step(5, 'it was turned');
	await key('u', 'KeyU');
	await step(6, 'the turn was undone');
	expect(/Hold Shift/.test(await text()), 'the new bar is still picked: ' + await text());
	await clickPart('bar 1', true, [0.8, 0.5, 1]);
	expect(/Press F/.test(await text()), 'both are picked: ' + await text());
	await key('f', 'KeyF');
	await step(7, 'they are joined');
	await key('c', 'KeyC');
	await step(8, 'the plates are chosen');
	const plates = (await names()).filter((n) => /^plate/.test(n));
	expect(plates.length > 0, 'and there are some: ' + plates.join(', '));
	await picture(join(out, 'tutorial-2-plates.png'));
	await clickPart('bar 2', false, [0.5, 0.5, 1]);
	await key('Delete', 'Delete');
	await step(9, 'a part was removed');
	await clickControl('check');
	await step(9, 'checked, the parts list still to come');
	await clickControl('parts');
	await step(10, 'the last step');
	await clickControl('tutorialStop');
	await step(0, 'the tutorial is over');
	expect(JSON.stringify(await names()) === JSON.stringify(mine) && await own() === before, 'the own structure is back, as it was');
	expect(!(await disabled('save')), 'and can be saved');
	await clickControl('tutorialStart');
	await clickControl('tutorialNext');
	await step(2, 'Skip goes on');
	await clickControl('tutorialStop');
	await step(0, 'Stop ends it halfway');
	await clickControl('tutorialStart');
	await key('a', 'KeyA');
	await clickPart('bar 1', false, [0.1, 0.5, 1]);
	await key('a', 'KeyA');
	await step(2, 'a second bar before looking around');
	await drag(60);
	await step(4, 'does not have to be added again');
	// the way back fails once (a lost request): the page must not show practice parts while its clicks reach the user's own
	await evaluate(`(() => { const real = window.fetch; window.fetch = (p, o) => {
		if (p !== 'api/structure') return real(p, o);
		window.fetch = real;
		return Promise.reject(new Error('lost'));
	}; })()`);
	await clickControl('tutorialStop');
	await step(4, 'the tutorial stays when its end fails');
	expect((await names()).includes('bar 2') && await disabled('save'), 'on the practice structure, which cannot be saved');
	await clickPart('bar 1', false, [0.5, 0.5, 1]);
	await key('Delete', 'Delete');
	expect(/load this page again/.test(await evaluate('window.editorTest.problems()')), 'a click is refused');
	expect(await own() === before, 'and the own structure is untouched');
	await clickControl('tutorialStop');
	await step(0, 'Stop works the next time');
	expect(JSON.stringify(await names()) === JSON.stringify(mine) && await own() === before, 'the own structure is back');
	console.log('all steps as expected');
} finally {
	close();
}
