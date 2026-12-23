// Measures how fast the editor's page draws, headless: turns the camera round the structure for some seconds, as a drag
// does, and counts the frames that came, then times five picks. Start the editor first (from editor/: java ...
// EditorServer <a copy of a structure> 7071), then
//   node tools/pictures/editor-frames.mjs [url] [seconds]
// Chrome draws in software here (SwiftShader, no graphics card), so the frames a second compare one version of the page
// with another on one machine; they are not what a laptop with a graphics card gets. The triangle count holds anywhere.
import { open, close, evaluate } from './editor-page.mjs';

const url = process.argv[2] || 'http://localhost:7071/';
const seconds = Number(process.argv[3] || 6);
try {
	await open(url);
	// when the page slows down it draws fewer pixels while turning: a first turn lets it settle, the second is measured
	const first = await evaluate(`window.editorTest.turnFor(${seconds})`);
	const turn = await evaluate(`window.editorTest.turnFor(${seconds})`);
	const pick = await evaluate('window.editorTest.timePicks(5)');
	const round = (x) => Math.round(x * 10) / 10;
	console.log(JSON.stringify({ triangles: turn.triangles, drawCalls: turn.calls, fpsFirst: round(first.fps), fps: round(turn.fps),
		pixelsPerPixel: turn.ratio, pickMs: pick.map(Math.round), graphics: turn.graphics }));
} finally {
	close();
}
