// The tutorial: a few steps on a practice structure of its own (the server puts the user's structure aside and gives it
// back untouched at the end). Each step says what to do now, from what is picked and built so far, and the next step comes
// when it has really been done; so a wrong click changes the text, not the lesson. app.js makes it, with what it needs:
//   say(element, pieces)    shows text, pieces being plain text or { k: 'A' } for a key
//   state()                 { placed, joints, canUndo, removable, picked, face, second }: how many placed parts and joints there
//                           are, whether there is something to undo, whether Delete can take what is picked, whether a
//                           placed part is picked, with a face clicked, and a second one with it
//   start(), end()          to the practice structure and back; each answers whether it could
// and tells it what happens: did(what) after something was done ('turn', 'view', ...), look() when the picks changed.
window.smartCubesTutorial = function (app) {
	'use strict';

	const panel = document.getElementById('tutorial');
	const titleEl = document.getElementById('tutorialTitle');
	const textEl = document.getElementById('tutorialText');
	const nextEl = document.getElementById('tutorialNext');
	const stopEl = document.getElementById('tutorialStop');

	// Each step: title; text(state) what to do now; done(state, did) whether it is done, did holding what was done during
	// this step; show: the ids of the controls it is about, outlined.
	const STEPS = [
		{
			title: 'The first bar',
			text: function () {
				return ['This is an empty practice structure: nothing here touches your own. At the top choose ', { k: 'bar' }, ' and length ', { k: '5' },
					', click in the empty view, then press ', { k: 'A' }, ' (or the Add button).'];
			},
			done: function (s) { return s.placed >= 1; },
			show: ['partKind', 'length', 'add']
		},
		{
			title: 'Look around',
			text: function () { return ['Drag with the left button to turn the view. (Right-drag moves it, the wheel zooms.) Turn it so you look at the bar a little from above.']; },
			done: function (s, did) { return did.has('view'); },
			show: []
		},
		{
			title: 'A second bar',
			text: function (s) {
				if (!s.placed) return ['The bar is gone: press ', { k: 'A' }, ' to add one again.'];
				if (!s.face) return ['A new part goes against the face you click. Click the ', { k: 'top' }, ' face of the bar, near one end: the bar turns yellow.'];
				return ['Now press ', { k: 'A' }, '. The new bar comes straight out of the face you clicked, with room for a joint between.'];
			},
			done: function (s) { return s.placed >= 2; },
			show: ['add']
		},
		{
			title: 'Turn a part',
			text: function (s) {
				if (!s.placed) return ['No bar is left to turn: press ', { k: 'A' }, ' to add one.'];
				if (!s.picked) return ['Click the new bar to pick it.'];
				return ['The yellow bar is the picked one. Press ', { k: 'X' }, ' or ', { k: 'Y' }, ' to lay it over: each press is a quarter turn.'];
			},
			done: function (s, did) { return did.has('turn'); },
			show: ['turnX', 'turnY', 'turnZ']
		},
		{
			title: 'Undo',
			text: function (s) {
				if (!s.canUndo) return ['There is nothing to undo yet: press ', { k: 'A' }, ' to add a bar, then ', { k: 'U' }, ' to take it back.'];
				return ['Press ', { k: 'U' }, ' to take back the last thing you did. Every click can be undone, one at a time.'];
			},
			done: function (s, did) { return did.has('undo'); },
			show: ['undo']
		},
		{
			title: 'Join the two bars',
			text: function (s) {
				if (!s.placed) return ['A joint needs two parts: press ', { k: 'A' }, ' to add the first.'];
				if (s.placed < 2) return ['A joint needs two parts: click a face of the bar and press ', { k: 'A' }, ' to add one.'];
				if (!s.picked) return ['Click one of the bars (yellow).'];
				if (!s.second) return ['One bar is picked (yellow). Hold ', { k: 'Shift' }, ' and click the ', { k: 'other' }, ' bar: it turns pink.'];
				return ['Press ', { k: 'F' }, ' for a fixed joint: its clicker and plates come by themselves. (', { k: 'T' }, ' and ', { k: 'B' },
					' make joints that turn.) If the editor says they do not meet, press ', { k: 'U' }, ' until the new bar stands on the first.'];
			},
			done: function (s) { return s.joints >= 1; },
			show: ['joinFixed']
		},
		{
			title: 'Choose the plates',
			text: function (s) {
				if (s.placed < 2) return ['Plates go across a joint, and a joint needs two parts: add one with ', { k: 'A' }, ', then join them.'];
				if (!s.joints) return ['The joint is gone. Pick one bar, shift-click the other and press ', { k: 'F' }, ' to join them again.'];
				return ['A fixed joint gets stiff from plates across it. Press ', { k: 'C' }, ': the editor chooses them for the whole structure. A few seconds here, a minute or two on the printer stand.'];
			},
			done: function (s, did) { return s.joints >= 1 && did.has('plates'); },
			show: ['plates']
		},
		{
			title: 'Take something away',
			text: function (s) {
				if (!s.placed) return ['Nothing is left to take away: press ', { k: 'A' }, ' to add a bar.'];
				if (!s.removable) return ['Click a green plate or a bar to pick it.'];
				return ['Press ', { k: 'Delete' }, ' to remove what is picked: a bar goes with all its joints. For a clicker or a plate, the Remove button at the top says what goes: that plate, or the joint.'];
			},
			done: function (s, did) { return did.has('remove') || did.has('unjoin') || did.has('unplate'); },
			show: ['remove']
		},
		{
			title: 'Check, and count the parts',
			text: function (s, did) {
				if (!did.has('check')) return ['Press the ', { k: 'Check all' }, ' button: it looks for parts in each other\'s way and joints that cannot hold. The answer comes at the top right.'];
				return ['Now press ', { k: 'Parts list' }, ': how many of each part to print, at the bottom right.'];
			},
			done: function (s, did) { return did.has('check') && did.has('parts'); },
			show: ['check', 'parts']
		},
		{
			title: 'That is all of it',
			text: function () {
				return ['In your own structure, ', { k: 'Save' }, ' writes it to its file and ', { k: 'Print files' }, ' writes one STL per part. (Both are off while you practise.) '
					+ 'The printer stand is these same steps: bars 10 and 12 long, braces 10 long, and four feet, each chosen at the top before you press ', { k: 'A' },
					'. Practise on if you like; the button below brings your own structure back.'];
			},
			done: function () { return false; },
			show: ['save', 'print']
		}
	];

	let step = -1;            // which of STEPS is shown; -1: no tutorial
	let did = new Set();
	let changing = false;     // on the way to or from the practice structure

	function show() {
		const s = STEPS[step];
		document.querySelectorAll('.tutorial-here').forEach(function (e) { e.classList.remove('tutorial-here'); });
		panel.style.display = s ? 'block' : 'none';
		if (!s) return;
		titleEl.textContent = 'Step ' + (step + 1) + ' of ' + STEPS.length + ': ' + s.title;
		app.say(textEl, s.text(app.state(), did));
		s.show.forEach(function (id) { document.getElementById(id).classList.add('tutorial-here'); });
		nextEl.style.display = step < STEPS.length - 1 ? '' : 'none';
		stopEl.textContent = step < STEPS.length - 1 ? 'Stop the tutorial' : 'Back to my structure';
	}

	function look() {
		if (step < 0 || changing) return;
		while (STEPS[step].done(app.state(), did)) { // the last is never done
			step++;
			did = new Set(); // what a later step asks for must be done during it
		}
		show();
	}

	async function start() {
		if (step >= 0 || changing) return;
		changing = true;
		const ok = await app.start();
		changing = false;
		if (!ok) return;
		step = 0;
		did = new Set();
		show();
	}

	async function stop() {
		if (step < 0 || changing) return;
		changing = true;
		const ok = await app.end();
		changing = false;
		if (!ok) return;
		step = -1;
		show();
	}

	nextEl.addEventListener('click', function () {
		if (changing || step >= STEPS.length - 1) return;
		step++;
		did = new Set();
		show();
	});
	stopEl.addEventListener('click', stop);

	return {
		start: start,
		look: look,
		did: function (what) { if (step >= 0) did.add(what); look(); },
		step: function () { return step; }
	};
};
