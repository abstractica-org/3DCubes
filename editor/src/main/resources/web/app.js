// The SmartCubes editor's page: a thin 3D view of the structure the server keeps, and the clicks.
// It fetches /api/structure (every part: its name, mesh id, a 4x4 column-major matrix in mm, and whether it is
// placed), loads each distinct mesh once from /api/mesh/{id} (GLB), and draws every part as an instance of its mesh.
// A click picks a part (and the face hit), a shift-click a second part to join it to; the buttons and keys send the
// clicks to the server, which answers with
// what changed (parts removed by name, parts added and their meshes, the quick check's problems); the page applies that.
// Everything that matters is decided in Java. The structure's z is up.
(function () {
	'use strict';

	const statusEl = document.getElementById('status');
	const pickedEl = document.getElementById('picked');
	const problemsEl = document.getElementById('problems');
	const viewEl = document.getElementById('view');
	const lengthEl = document.getElementById('length');
	const partKindEl = document.getElementById('partKind'); // what Add adds: bar, brace or foot
	const listEl = document.getElementById('list');
	const buttons = {
		add: document.getElementById('add'), turnX: document.getElementById('turnX'),
		turnY: document.getElementById('turnY'), turnZ: document.getElementById('turnZ'),
		remove: document.getElementById('remove'), undo: document.getElementById('undo'),
		check: document.getElementById('check'),
		joinFixed: document.getElementById('joinFixed'), joinTurning: document.getElementById('joinTurning'),
		joinBearing: document.getElementById('joinBearing'),
		parts: document.getElementById('parts'), save: document.getElementById('save'),
		stiffen: document.getElementById('stiffen'), plates: document.getElementById('plates'),
		print: document.getElementById('print')
	};
	const SECOND_COLOUR = new THREE.Color(0xff8fd0);   // the part shift-clicked to join to: pink

	// Colours by the kind of part, from the made part's name.
	function colourOf(partName) {
		if (/Clicker/.test(partName)) return 0xe8862a;   // clickers: orange
		if (/Plate/.test(partName)) return 0x3f9e6e;     // plates: green
		if (/Axle/.test(partName)) return 0xc0392b;      // axles: red
		if (/Bearing/.test(partName)) return 0x7f8c8d;   // bearings: grey
		if (/^(Cube|CrossBrick|Bar)/.test(partName)) return 0x4a78b5; // bars: blue
		return 0x8e6bb8;                                 // anything else: purple
	}
	const PICKED_COLOUR = new THREE.Color(0xffd21f);   // the picked part: yellow

	THREE.Object3D.DefaultUp.set(0, 0, 1);

	// the faster graphics card where a laptop has two; the picture need not outlive its frame (nothing reads it later)
	// Edges are smoothed by drawing two pixels each way for one shown (RATIOS), not by the browser's own smoothing, which
	// cannot be turned off again when it proves too slow.
	const renderer = new THREE.WebGLRenderer({ antialias: false, powerPreference: 'high-performance' });
	const RATIOS = [2, 1, 0.6];       // pixels drawn each way for one of the screen's, sharpest first
	const MOST = [3, 2, 1.2];         // and at most this many for one of the page's, on a very fine screen
	const SLOW_FRAME = 45;            // ms a frame: slower than this, turning the view does not feel smooth
	let level = 0;                    // which of RATIOS to draw with while the view turns: a step down when frames come slowly
	function ratioAt(l) { return Math.min(RATIOS[l] * window.devicePixelRatio, MOST[l]); }
	renderer.setPixelRatio(ratioAt(level));
	renderer.setSize(viewEl.clientWidth, viewEl.clientHeight);
	viewEl.appendChild(renderer.domElement);

	const scene = new THREE.Scene();
	scene.background = new THREE.Color(0xf4f4f2);

	// one material for every part, kept: making it anew at each pick made the browser build its drawing program again.
	// Lambert, the cheapest that is lit: its light is worked out per corner, so each mesh needs a normal per face (loadMesh)
	const material = new THREE.MeshLambertMaterial({ color: 0xffffff });

	const camera = new THREE.PerspectiveCamera(35, viewEl.clientWidth / viewEl.clientHeight, 1, 100000);
	camera.up.set(0, 0, 1);

	const hemi = new THREE.HemisphereLight(0xffffff, 0x8a8a80, 0.65);
	hemi.position.set(0, 0, 1);
	scene.add(hemi);
	const sun = new THREE.DirectionalLight(0xffffff, 0.75);
	scene.add(sun);

	const controls = new THREE.OrbitControls(camera, renderer.domElement);
	controls.enableDamping = false;

	function render() {
		renderer.render(scene, camera);
	}
	// A mouse can report more moves than the screen shows: at most one drawing for each refresh of the screen.
	let renderAsked = false;
	function askRender() {
		if (renderAsked) return;
		renderAsked = true;
		requestAnimationFrame(function () { renderAsked = false; render(); });
	}

	function drawWith(ratio) {
		if (renderer.getPixelRatio() !== ratio) renderer.setPixelRatio(ratio);
	}

	// Calls then(ms) once the picture just asked for is really made, ms after it was asked for. The browser takes new
	// drawings faster than a slow machine makes them: without waiting they queue up, and the view goes on turning (and a
	// click waits) for seconds after the hand has stopped.
	function whenDrawn(then) {
		const gl = renderer.getContext();
		const asked = performance.now();
		const fence = gl.fenceSync ? gl.fenceSync(gl.SYNC_GPU_COMMANDS_COMPLETE, 0) : null; // none in the old WebGL 1
		gl.flush();
		(function look() {
			requestAnimationFrame(function () {
				if (fence && !gl.isContextLost() && gl.getSyncParameter(fence, gl.SYNC_STATUS) !== gl.SIGNALED) return look();
				if (fence) gl.deleteSync(fence);
				then(performance.now() - asked);
			});
		})();
	}

	// While the view turns: one picture at a time. Three slow ones running and the view turns with fewer pixels from then
	// on; a moment after it stops it is drawn sharp again.
	let drawing = false;              // a picture is being made
	let movedSince = false;           // the view turned again meanwhile
	let slowFrames = 0;
	let quickFrames = 0;
	let quickNeeded = 40;             // quick pictures running before the view turns sharper again; doubled at each step down
	let settle = null;
	function drawMoving() {
		clearTimeout(settle);
		settle = setTimeout(drawStill, 250);
		if (drawing) {
			movedSince = true;
			return;
		}
		drawing = true;
		movedSince = false;
		drawWith(ratioAt(level));
		render();
		whenDrawn(function (ms) {
			drawing = false;
			slowFrames = ms > SLOW_FRAME ? slowFrames + 1 : 0;
			if (slowFrames >= 3 && level < RATIOS.length - 1) {
				level++;
				slowFrames = 0;
				quickNeeded *= 2;
			}
			quickFrames = ms < SLOW_FRAME / 2 ? quickFrames + 1 : 0;
			if (quickFrames >= quickNeeded && level > 0) { // it was slow for a while only (something else kept the machine busy)
				level--;
				quickFrames = 0;
			}
			if (movedSince) drawMoving();
		});
	}
	function drawStill() {
		if (drawing) {
			settle = setTimeout(drawStill, 100);
			return;
		}
		drawWith(ratioAt(level < 2 ? 0 : 1)); // where even one pixel for one was slow, two would keep the next turn waiting
		askRender();
	}
	controls.addEventListener('change', drawMoving);
	window.addEventListener('resize', function () {
		camera.aspect = viewEl.clientWidth / viewEl.clientHeight;
		camera.updateProjectionMatrix();
		renderer.setSize(viewEl.clientWidth, viewEl.clientHeight);
		render();
	});

	// What the page knows: the geometry and made part of each mesh id, and every part by name, in the server's order.
	const loader = new THREE.GLTFLoader();
	const geometries = {};
	const partOfMesh = {};
	let parts = new Map();            // name -> { name, mesh, matrix, placed }
	let drawn = [];                   // the InstancedMeshes in the scene
	let picked = null;                // { name, point: [x, y, z] or null, ray: the view direction, or null }
	let second = null;                // the part to join the picked one to: { name, point }, or null
	let canUndo = false;
	let busy = false;

	function loadMesh(id) {
		return new Promise(function (resolve, reject) {
			loader.load('api/mesh/' + encodeURIComponent(id), function (gltf) {
				let geometry = null;
				gltf.scene.traverse(function (o) {
					if (o.isMesh && !geometry) geometry = o.geometry;
				});
				if (!geometry) reject(new Error('no mesh in ' + id));
				else {
					geometry = geometry.toNonIndexed(); // each triangle its own corners, so each face its own normal: flat faces
					geometry.computeVertexNormals();
					geometry.computeBoundingBox();
					resolve(geometry);
				}
			}, undefined, function () { reject(new Error('The shape ' + id + ' did not come from the server')); });
		});
	}

	async function loadMeshes(meshes, into) {
		const known = into || geometries;
		await Promise.all(meshes.filter(function (m) { return !known[m.id]; }).map(async function (m) {
			known[m.id] = await loadMesh(m.id);
			partOfMesh[m.id] = m.part;
		}));
	}

	// Draws every part again: one InstancedMesh per mesh id, the picked part in yellow.
	function redraw() {
		drawn.forEach(function (m) { scene.remove(m); m.dispose(); });
		drawn = [];
		const partsOfMesh = {};
		parts.forEach(function (p) { (partsOfMesh[p.mesh] = partsOfMesh[p.mesh] || []).push(p); });
		const matrix = new THREE.Matrix4();
		Object.keys(partsOfMesh).forEach(function (id) {
			const list = partsOfMesh[id];
			const mesh = new THREE.InstancedMesh(geometries[id], material, list.length);
			list.forEach(function (p, i) { mesh.setMatrixAt(i, matrix.fromArray(p.matrix)); });
			mesh.instanceMatrix.needsUpdate = true;
			mesh.userData.partNames = list.map(function (p) { return p.name; });
			mesh.userData.colour = colourOf(partOfMesh[id]);
			scene.add(mesh);
			drawn.push(mesh);
		});
		recolour();
	}

	// Gives every part drawn its colour (the picked part yellow, the second pink) and draws: all a pick needs.
	function recolour() {
		const colour = new THREE.Color();
		drawn.forEach(function (mesh) {
			colour.setHex(mesh.userData.colour);
			mesh.userData.partNames.forEach(function (name, i) {
				mesh.setColorAt(i, picked && picked.name === name ? PICKED_COLOUR
					: second && second.name === name ? SECOND_COLOUR : colour);
			});
			mesh.instanceColor.needsUpdate = true;
		});
		askRender();
	}

	function boundingBox() {
		const box = new THREE.Box3();
		const partBox = new THREE.Box3();
		const matrix = new THREE.Matrix4();
		parts.forEach(function (p) {
			box.union(partBox.copy(geometries[p.mesh].boundingBox).applyMatrix4(matrix.fromArray(p.matrix)));
		});
		return box;
	}

	// Points the camera at the whole structure, from the front left and above.
	function frame(box, leastRadius) {
		const centre = box.getCenter(new THREE.Vector3());
		const radius = Math.max(box.getSize(new THREE.Vector3()).length() / 2, leastRadius || 50);
		const distance = radius / Math.sin(THREE.MathUtils.degToRad(camera.fov / 2)) * 1.05;
		const direction = new THREE.Vector3(-0.9, -1.6, 1.0).normalize();
		camera.position.copy(centre).addScaledVector(direction, distance);
		camera.near = distance / 100;
		camera.far = distance * 10;
		camera.updateProjectionMatrix();
		controls.target.copy(centre);
		controls.update();
		sun.position.copy(centre).add(new THREE.Vector3(-1, -2, 3).multiplyScalar(radius));
		sun.target.position.copy(centre);
		scene.add(sun.target);
	}

	const graphics = graphicsName();
	function showStatus(name) {
		let meshes = new Set();
		parts.forEach(function (p) { meshes.add(p.mesh); });
		statusEl.textContent = (practice ? 'Practice structure' : name) + ': ' + parts.size + ' parts, ' + meshes.size + ' shapes'
			+ (/swiftshader|llvmpipe|softpipe|basic render/i.test(graphics) ? '. This browser draws without the graphics card, so turning the view is slow: switch on hardware (graphics) acceleration in its settings' : '');
	}

	function showProblems(problems, what, heading) {
		problemsEl.style.display = 'block';
		problemsEl.className = 'panel' + (problems.length ? ' bad' : '');
		problemsEl.textContent = '';
		const title = document.createElement('div');
		title.textContent = heading || (problems.length ? what + ': ' + problems.length + ' problem' + (problems.length > 1 ? 's' : '')
			: what + ': nothing wrong');
		problemsEl.appendChild(title);
		if (problems.length) {
			const ul = document.createElement('ul');
			problems.forEach(function (line) {
				const li = document.createElement('li');
				li.textContent = line;
				ul.appendChild(li);
			});
			problemsEl.appendChild(ul);
		}
	}

	function updateButtons() {
		const placed = picked && parts.has(picked.name) && parts.get(picked.name).placed;
		buttons.add.disabled = busy || (parts.size > 0 && (!placed || !picked.ray)); // on an empty structure A adds the first part
		buttons.turnX.disabled = buttons.turnY.disabled = buttons.turnZ.disabled = busy || !placed;
		buttons.remove.disabled = busy || !(placed || isJointPart() || isPlatePart());
		buttons.remove.textContent = isStiffenerPart() ? 'Remove stiffener (Del)' : isJointPart() ? 'Remove joint (Del)'
			: isPlatePart() ? 'Remove plate (Del)' : 'Remove (Del)';
		buttons.stiffen.disabled = busy || !isJointPart();
		const pair = placed && second && parts.has(second.name) && parts.get(second.name).placed;
		buttons.joinFixed.disabled = buttons.joinTurning.disabled = buttons.joinBearing.disabled = busy || !pair;
		buttons.undo.disabled = busy || !canUndo;
		buttons.check.disabled = buttons.parts.disabled = buttons.plates.disabled = tutorialStartEl.disabled = document.getElementById('tutorialStart2').disabled
			= document.getElementById('tutorialStop').disabled = busy;
		buttons.save.disabled = buttons.print.disabled = busy || practice; // a practice structure has no file; the server refuses too
	}

	// whether the picked part is a flat plate's (named "plate k: ..."), which Delete removes
	function isPlatePart() {
		return !!(picked && parts.has(picked.name) && /^plate \d+: /.test(picked.name));
	}

	// whether the picked part looks like one of a joint's stiffening plates, by its name: only for the button's label; the
	// server decides, from the joint without each stiffener
	function isStiffenerPart() {
		return isJointPart() && /^joint \d+: ((long plate|side corner|inside corner|outside corner) at |base clicker at )/.test(picked.name);
	}

	// whether the picked part is one of a joint's own parts (named "joint i: ..."), which Delete takes away with its joint
	function isJointPart() {
		return !!(picked && parts.has(picked.name) && /^joint \d+: /.test(picked.name));
	}

	// Shows the next-step line: pieces are plain text, or { k: 'A' } for a key drawn as a key. Part names go in as text.
	function hint(pieces) {
		say(pickedEl, pieces);
	}

	function say(element, pieces) {
		element.textContent = '';
		pieces.forEach(function (p) {
			if (typeof p === 'string') element.appendChild(document.createTextNode(p));
			else {
				const k = document.createElement('kbd');
				k.textContent = p.k;
				element.appendChild(k);
			}
		});
	}

	// what A adds now, in words: "a 3-long bar", "a foot"
	function whatAdds() {
		const kind = partKindEl.value;
		return kind === 'foot' ? 'a foot' : 'a ' + lengthEl.value + '-long ' + kind;
	}

	function showPicked() {
		if (second && (!parts.has(second.name) || !picked || second.name === picked.name)) second = null;
		if (!picked || !parts.has(picked.name)) {
			picked = null;
			second = null;
			if (parts.size === 0) hint(['An empty structure. Choose bar, brace or foot at the top, then press ', { k: 'A' },
				' to add the first ' + partKindEl.value + '.']);
			else hint(['Click a part to pick it. Drag to turn the view, right-drag to move it, scroll to zoom. ', { k: 'H' }, ' shows the help.']);
		} else if (!parts.get(picked.name).placed) {
			const name = picked.name;
			if (second) hint([name + ' picked: it is part of a joint and cannot be joined. To join, pick a bar first, then shift-click the other.']);
			else if (isStiffenerPart()) hint([name + ' picked (a stiffening plate).  ', { k: 'Delete' }, ' removes this stiffening plate  ·  ', { k: 'P' }, ' adds another.']);
			else if (isJointPart()) hint([name + ' picked (part of a joint).  ', { k: 'Delete' }, ' removes the joint  ·  ', { k: 'P' }, ' adds a stiffening plate to it.']);
			else if (isPlatePart()) hint([name + ' picked.  ', { k: 'Delete' }, ' removes this plate.']);
			else hint([name + ' picked: it follows from bearing joints. Pick a bar to change it.']);
		} else if (second && parts.get(second.name).placed) {
			hint([picked.name + ' and ' + second.name + ' picked. Join them:  ', { k: 'F' }, ' fixed  ·  ', { k: 'T' }, ' turning  ·  ', { k: 'B' },
				' turning on the ball bearing (' + second.name + ' turns). Shift-click empty space to let go of ' + second.name + '.']);
		} else if (second) {
			hint([picked.name + ' and ' + second.name + ' picked: only a bar, a brace or a foot can be joined. Shift-click another part.']);
		} else {
			hint([picked.name + ' picked.  ']
				.concat(picked.ray ? [{ k: 'A' }, ' adds ' + whatAdds() + ' against the face you clicked  ·  ']
					: ['Click one of its faces to add a part there  ·  '])
				.concat([{ k: 'X' }, ' ', { k: 'Y' }, ' ', { k: 'Z' }, ' turn it  ·  ', { k: 'Delete' }, ' removes it  ·  shift-click another part to join the two.']));
		}
		updateButtons();
		tutorial.look();
	}

	// The help panel: open on a first visit, then as the user left it.
	const helpEl = document.getElementById('help');
	function setHelp(open) {
		helpEl.classList.toggle('open', open);
		try { localStorage.setItem('smartcubes-editor-help', open ? 'open' : 'closed'); } catch (e) { /* private window: not kept */ }
	}
	let helpWas = null;
	try { helpWas = localStorage.getItem('smartcubes-editor-help'); } catch (e) { /* not kept */ }
	helpEl.classList.toggle('open', helpWas !== 'closed');
	document.getElementById('helpButton').addEventListener('click', function () { setHelp(!helpEl.classList.contains('open')); });
	document.getElementById('helpClose').addEventListener('click', function () { setHelp(false); });

	// The tutorial (tutorial.js), on a practice structure the server keeps beside the user's own.
	const tutorialStartEl = document.getElementById('tutorialStart');
	let practice = false;             // the practice structure is shown
	async function toPractice(on) {
		if (busy) return false;
		busy = true;
		updateButtons();
		try {
			const response = await fetch(on ? 'api/practice/start' : 'api/practice/end', { method: 'POST' });
			if (!response.ok) throw new Error('HTTP ' + response.status);
			await show(on);
			problemsEl.style.display = listEl.style.display = 'none';
			return true;
		} catch (e) {
			// The page still shows what it did, and says so in each click's X-Practice: the server, if it has gone over,
			// refuses those. A tutorial that did not start is ended there too; one that did not end keeps its Stop button.
			if (on) await fetch('api/practice/end', { method: 'POST' }).catch(function () { /* the message below says it */ });
			showProblems([e.message], 'Not done');
			return false;
		} finally {
			busy = false;
			showPicked();
		}
	}
	const tutorial = window.smartCubesTutorial({
		say: say,
		state: function () {
			let placed = 0;
			const joints = new Set();
			parts.forEach(function (p, name) {
				if (p.placed) placed++;
				const joint = /^joint (\d+): /.exec(name);
				if (joint) joints.add(joint[1]);
			});
			const isPlaced = function (pick) { return !!(pick && parts.has(pick.name) && parts.get(pick.name).placed); };
			return { placed: placed, joints: joints.size, canUndo: canUndo,
				removable: isPlaced(picked) || isJointPart() || isPlatePart(), picked: isPlaced(picked), face: isPlaced(picked) && !!picked.ray, second: isPlaced(second) };
		},
		start: function () { setHelp(false); turnedFrom = null; return toPractice(true); },
		end: function () { return toPractice(false); }
	});
	tutorialStartEl.addEventListener('click', function () { tutorial.start(); });
	document.getElementById('tutorialStart2').addEventListener('click', function () { tutorial.start(); });
	let turnedFrom = null;            // the way the camera looked when a drag began
	const looking = function () { return camera.position.clone().sub(controls.target).normalize(); };
	controls.addEventListener('start', function () { turnedFrom = turnedFrom || looking(); }); // several small drags add up
	controls.addEventListener('end', function () { 
		if (!turnedFrom || turnedFrom.angleTo(looking()) <= 0.1) return;
		turnedFrom = null;
		tutorial.did('view');
	});

	// Picking: a click (not a drag) on a part picks it and the face under the pointer.
	const raycaster = new THREE.Raycaster();
	let downAt = null;
	renderer.domElement.addEventListener('pointerdown', function (e) {
		downAt = [e.clientX, e.clientY];
		// the view's controls cancel the press, so the canvas never takes the focus: give it up here, else the part
		// choice or the length box keeps it and every key goes to them (run 30's review: A did nothing, F changed the choice)
		if (document.activeElement && document.activeElement !== document.body) document.activeElement.blur();
	});
	renderer.domElement.addEventListener('pointerup', function (e) {
		if (!downAt || Math.hypot(e.clientX - downAt[0], e.clientY - downAt[1]) > 4) return;
		const rect = renderer.domElement.getBoundingClientRect();
		const pointer = new THREE.Vector2((e.clientX - rect.left) / rect.width * 2 - 1, -(e.clientY - rect.top) / rect.height * 2 + 1);
		pickAt(pointer, e.shiftKey);
	});

	function pickAt(pointer, shift) {
		raycaster.setFromCamera(pointer, camera);
		const hit = raycaster.intersectObjects(drawn, false)[0];
		if (shift && picked) {
			// a shift-click picks the second part, to join the picked one to; on nothing, or on the picked part, it lets go of it
			const name = hit ? hit.object.userData.partNames[hit.instanceId] : null;
			second = name && name !== picked.name ? { name: name, point: hit.point.toArray() } : null;
		} else if (!hit) {
			picked = null;
			second = null;
		} else {
			second = null;
			// the server finds the face from where this ray went into the part
			picked = { name: hit.object.userData.partNames[hit.instanceId], point: hit.point.toArray(), ray: raycaster.ray.direction.toArray() };
		}
		showPicked();
		recolour();
	}

	// Sends a click and applies the answer: removed names go, added parts come, meshes the page lacks are fetched first.
	// Answers whether the server did it.
	async function send(method, path, body, working) {
		if (busy) return false;
		let done = false;
		busy = true;
		updateButtons();
		statusEl.textContent = working || 'Working…';
		const started = Date.now();
		const ticking = working ? setInterval(function () {
			statusEl.textContent = working + ' ' + Math.round((Date.now() - started) / 1000) + ' s';
		}, 1000) : null;
		try {
			const response = await fetch(path, {
				method: method,
				headers: Object.assign({ 'X-Practice': practice ? '1' : '0' }, body ? { 'Content-Type': 'application/json' } : {}),
				body: body ? JSON.stringify(body) : undefined
			});
			const text = await response.text();
			let answer;
			try { answer = JSON.parse(text); } catch (e) { throw new Error('HTTP ' + response.status + ': ' + text.slice(0, 200)); }
			if (!response.ok) throw new Error(answer.error || ('HTTP ' + response.status));
			if (answer.change) await showPlates(answer);
			else if (answer.removed) await applyChange(answer);
			else if (answer.stls !== undefined) showList('Print files', answer.stls + ' STL files and parts.txt in ' + answer.folder
				+ (answer.oldFilesRemoved.length ? '\nRemoved, from an earlier print and no longer needed: ' + answer.oldFilesRemoved.join(', ') : ''));
			else if (answer.problems) showProblems(answer.problems, 'Full check');
			else if (answer.rows) showList('Parts list', answer.text);
			else if (answer.saved) showList('Saved', answer.saved);
			done = true;
		} catch (e) {
			showProblems([e.message], 'Not done');
		} finally {
			if (ticking) clearInterval(ticking);
			busy = false;
			showStatus(structureName);
			showPicked();
			if (done) tutorial.did(path.replace('api/', ''));
		}
		return done;
	}

	function showList(title, text) {
		listEl.style.display = 'block';
		listEl.textContent = title + '\n' + text;
	}

	async function applyChange(change) {
		const wasEmpty = parts.size === 0;
		await loadMeshes(change.meshes);
		const gone = new Set(change.removed);
		const next = new Map();
		parts.forEach(function (p, name) { if (!gone.has(name)) next.set(name, p); });
		change.added.forEach(function (p) { next.set(p.name, p); });
		parts = next;
		canUndo = change.canUndo;
		if (picked && gone.has(picked.name) && !parts.get(picked.name)?.placed) {
			// a joint's, an axle's or a plate's part that went: its name may now be another's (unjoining renumbers the
			// later joints), so the pick goes with it rather than move to a part never clicked
			picked = null;
		}
		if (picked) {
			// a part that moved keeps its pick, but its face is no longer where it was
			if (change.added.some(function (p) { return p.name === picked.name; })) picked = { name: picked.name, point: null, ray: null };
		}
		const addedPlaced = change.added.filter(function (p) { return p.placed && !gone.has(p.name); });
		if (addedPlaced.length === 1) picked = { name: addedPlaced[0].name, point: null, ray: null }; // a new bar is picked
		if (second && change.added.some(function (p) { return p.name === second.name; })) second = null;
		redraw();
		if (wasEmpty && parts.size > 0) frame(boundingBox(), 160); // the first part: the camera looks at it, with room for the next ones (mm)
		showProblems(change.problems, 'Check');
	}

	// what choosing plates did: the change, then how many plates came and each fixed joint still bare, with the check
	async function showPlates(answer) {
		await applyChange(answer.change);
		const bare = answer.bare.map(function (b) { return 'joint ' + b.joint + ' (' + b.a + ' to ' + b.b + ') is bare: ' + b.why; });
		const lines = bare.concat(answer.change.problems);
		showProblems(lines, 'Choose plates', 'Choose plates: ' + answer.added + ' plate' + (answer.added === 1 ? '' : 's') + ' added'
			+ (answer.leftOut ? ', ' + answer.leftOut + ' left out (on a plate already there)' : '')
			+ (bare.length ? ', ' + bare.length + ' fixed joint' + (bare.length > 1 ? 's' : '') + ' bare' : ', every fixed joint plated')
			+ (answer.change.problems.length ? ', ' + answer.change.problems.length + ' problems' : ''));
	}

	buttons.add.addEventListener('click', function () {
		if (parts.size === 0) {
			send('POST', 'api/add', { nextTo: null, length: Number(lengthEl.value), part: partKindEl.value });
			return;
		}
		if (!picked || !picked.ray) return;
		send('POST', 'api/add', { nextTo: picked.name, point: picked.point, ray: picked.ray, length: Number(lengthEl.value), part: partKindEl.value });
	});
	// the length box follows the chosen part: a bar 1 to 40 cells, a brace 2 to 12 (as printed), a foot has none
	lengthEl.addEventListener('input', function () { showPicked(); });
	partKindEl.addEventListener('change', function () {
		const kind = partKindEl.value;
		lengthEl.disabled = kind === 'foot';
		lengthEl.min = kind === 'brace' ? 2 : 1;
		lengthEl.max = kind === 'brace' ? 12 : 40;
		buttons.add.textContent = 'Add ' + kind + ' (A)';
		showPicked();
		partKindEl.blur(); // a choice made, the keys are the editor's again (a focused select would take A or F as a choice)
	});
	['X', 'Y', 'Z'].forEach(function (axis) {
		buttons['turn' + axis].addEventListener('click', function () {
			if (picked) send('POST', 'api/turn', { name: picked.name, axis: axis });
		});
	});
	buttons.remove.addEventListener('click', function () {
		if (isJointPart()) send('POST', 'api/unjoin', { name: picked.name });
		else if (isPlatePart()) send('POST', 'api/unplate', { name: picked.name });
		else if (picked) send('POST', 'api/remove', { name: picked.name });
	});
	[['joinFixed', 'FIXED'], ['joinTurning', 'ROTATING_PLAIN'], ['joinBearing', 'ROTATING_BEARING']].forEach(function (b) {
		buttons[b[0]].addEventListener('click', async function () {
			if (!picked || !second) return;
			const b2 = second;
			const done = await send('POST', 'api/join', { a: picked.name, b: b2.name, kind: b[1], pointA: picked.point, pointB: b2.point });
			if (done && second === b2) { second = null; showPicked(); recolour(); } // joined: let go of the second part
		});
	});
	buttons.parts.addEventListener('click', function () { send('GET', 'api/parts'); });
	buttons.stiffen.addEventListener('click', function () { if (isJointPart()) send('POST', 'api/stiffen', { name: picked.name }); });
	buttons.plates.addEventListener('click', function () {
		send('POST', 'api/plates', null, 'Choosing plates (a minute or more on a big structure)…');
	});
	buttons.print.addEventListener('click', function () { send('POST', 'api/print', null, 'Making the print files at 128 segments a circle…'); });
	buttons.save.addEventListener('click', function () { send('POST', 'api/save'); });
	buttons.undo.addEventListener('click', function () { send('POST', 'api/undo'); });
	buttons.check.addEventListener('click', function () { send('GET', 'api/check'); });

	window.addEventListener('keydown', function (e) {
		const key = e.key.toLowerCase();
		let button = null;
		if ((e.ctrlKey || e.metaKey) && key === 's') button = buttons.save; // also from the length box: never the browser's own save
		else if (e.target === lengthEl) return; // typing there is not a key
		else if ((e.ctrlKey || e.metaKey) && key === 'z') button = buttons.undo;
		else if (e.ctrlKey || e.metaKey || e.altKey) return;
		else if (key === 'a') button = buttons.add;
		else if (key === 'x') button = buttons.turnX;
		else if (key === 'y') button = buttons.turnY;
		else if (key === 'z') button = buttons.turnZ;
		else if (key === 'delete' || key === 'backspace') button = buttons.remove;
		else if (key === 'u') button = buttons.undo;
		else if (key === 'f') button = buttons.joinFixed;
		else if (key === 't') button = buttons.joinTurning;
		else if (key === 'b') button = buttons.joinBearing;
		else if (key === 'p') button = buttons.stiffen;
		else if (key === 'c') button = buttons.plates;
		else if (key === 'h' || key === '?') button = document.getElementById('helpButton');
		if (button) {
			// the part choice keeps none of the editor's keys (letters, Delete, Backspace) for itself: not a pick by first letter, and
			// the choice gives the keys back (also when the same part was chosen again, which fires no change)
			if (e.target === partKindEl) partKindEl.blur();
			e.preventDefault();
			if (!button.disabled) button.click();
		}
	});

	let structureName = '';

	// Shows the server's structure, the practice one or not: nothing on the page changes until all of it has come.
	async function show(isPractice) {
		const response = await fetch('api/structure', { headers: { 'X-Practice': isPractice ? '1' : '0' } }); // refused when another tab has just switched the server over
		if (!response.ok) throw new Error('/api/structure: ' + response.status);
		const structure = await response.json();
		const fresh = {}; // not those kept: the other structure's shapes may have the same ids at another scale
		await loadMeshes(structure.meshes, fresh);
		Object.keys(geometries).forEach(function (id) {
			geometries[id].dispose();
			delete geometries[id];
		});
		Object.assign(geometries, fresh);
		practice = isPractice;
		structureName = structure.name;
		parts = new Map();
		picked = null;
		second = null;
		structure.parts.forEach(function (p) { parts.set(p.name, p); });
		canUndo = structure.canUndo;
		redraw();
		frame(boundingBox());
		render();
		showStatus(structureName);
		showPicked();
		window.editorReady = true;
	}

	// How long f and the drawing it asked for take, in ms: reading one pixel back waits until the picture is made.
	function timed(f) {
		const gl = renderer.getContext();
		const start = performance.now();
		f();
		gl.readPixels(0, 0, 1, 1, gl.RGBA, gl.UNSIGNED_BYTE, new Uint8Array(4));
		return performance.now() - start;
	}

	// What draws the page, as the browser names it: a graphics card, or a program (SwiftShader, llvmpipe).
	function graphicsName() {
		const gl = renderer.getContext();
		const info = gl.getExtension('WEBGL_debug_renderer_info');
		return String(gl.getParameter(info ? info.UNMASKED_RENDERER_WEBGL : gl.RENDERER));
	}

	// For tools/pictures/editor-clicks.mjs, which drives the page headless with real mouse and key events.
	window.editorTest = {
		// where a point of a part's bounding box is drawn, in CSS pixels of the page: its middle, or the point at the
		// fractions [fx, fy, fz] of the box's size from its low corner
		screenPoint: function (name, at) {
			const p = parts.get(name);
			if (!p) return null;
			const box = geometries[p.mesh].boundingBox.clone().applyMatrix4(new THREE.Matrix4().fromArray(p.matrix));
			const f = at || [0.5, 0.5, 0.5];
			const v = new THREE.Vector3(box.min.x + f[0] * (box.max.x - box.min.x), box.min.y + f[1] * (box.max.y - box.min.y),
				box.min.z + f[2] * (box.max.z - box.min.z)).project(camera);
			const rect = renderer.domElement.getBoundingClientRect();
			return [rect.left + (v.x + 1) / 2 * rect.width, rect.top + (1 - v.y) / 2 * rect.height];
		},
		picked: function () { return picked; },
		second: function () { return second; },
		list: function () { return listEl.textContent; },
		// a part's bounding box in mm, as drawn: [min x, y, z, max x, y, z]
		box: function (name) {
			const p = parts.get(name);
			if (!p) return null;
			const b = geometries[p.mesh].boundingBox.clone().applyMatrix4(new THREE.Matrix4().fromArray(p.matrix));
			return b.min.toArray().concat(b.max.toArray());
		},
		busy: function () { return busy; },
		tutorialStep: function () { return tutorial.step(); },
		// for tools/pictures/editor-frames.mjs: turns the view for so many seconds as a drag does, and tells how many
		// frames a second came and what one draws
		turnFor: async function (seconds) {
			const before = renderer.info.render.frame;
			const start = performance.now();
			while (performance.now() - start < 1000 * seconds) {
				camera.position.sub(controls.target).applyAxisAngle(new THREE.Vector3(0, 0, 1), 0.05).add(controls.target);
				controls.update();
				await new Promise(function (next) { requestAnimationFrame(next); });
			}
			timed(function () {}); // those still queued are part of the time
			return { fps: (renderer.info.render.frame - before) / (performance.now() - start) * 1000, triangles: renderer.info.render.triangles,
				calls: renderer.info.render.calls, ratio: RATIOS[level], graphics: graphicsName() };
		},
		// the milliseconds of each of n picks at points across the view, each until the new picture is there
		timePicks: function (n) {
			const ms = [];
			for (let i = 0; i < n; i++) {
				ms.push(timed(function () { pickAt(new THREE.Vector2(-0.3 + 0.6 * i / n, -0.2 + 0.4 * (i % 3) / 2), false); render(); }));
			}
			return ms;
		},
		parts: function () { return Array.from(parts.values()); },
		problems: function () { return problemsEl.textContent; },
		status: function () { return statusEl.textContent; },
		picking: function () { return pickedEl.textContent; }
	};

	// a page just loaded shows the user's own structure: a practice one left from before (a reload mid-tutorial) is over
	fetch('api/practice/end', { method: 'POST' }).then(function () { return show(false); }).catch(function (e) {
		statusEl.textContent = 'Could not show the structure: ' + e.message;
		console.error(e);
	});
})();
