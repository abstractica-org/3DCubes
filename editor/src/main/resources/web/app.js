// The SmartCubes editor's page: a thin 3D view of the structure the server keeps, and the clicks.
// It fetches /api/structure (every part: its name, mesh id, a 4x4 column-major matrix in mm, and whether it is
// placed), loads each distinct mesh once from /api/mesh/{id} (GLB), and draws every part as an instance of its mesh.
// A click picks a part (and the face hit); the buttons and keys send the clicks to the server, which answers with
// what changed (parts removed by name, parts added and their meshes, the quick check's problems); the page applies that.
// Everything that matters is decided in Java. The structure's z is up.
(function () {
	'use strict';

	const statusEl = document.getElementById('status');
	const pickedEl = document.getElementById('picked');
	const problemsEl = document.getElementById('problems');
	const viewEl = document.getElementById('view');
	const lengthEl = document.getElementById('length');
	const buttons = {
		add: document.getElementById('add'), turnX: document.getElementById('turnX'),
		turnY: document.getElementById('turnY'), turnZ: document.getElementById('turnZ'),
		remove: document.getElementById('remove'), undo: document.getElementById('undo'),
		check: document.getElementById('check')
	};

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

	const renderer = new THREE.WebGLRenderer({ antialias: true, preserveDrawingBuffer: true });
	renderer.setPixelRatio(window.devicePixelRatio);
	renderer.setSize(viewEl.clientWidth, viewEl.clientHeight);
	viewEl.appendChild(renderer.domElement);

	const scene = new THREE.Scene();
	scene.background = new THREE.Color(0xf4f4f2);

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
	controls.addEventListener('change', render);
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
					geometry.computeBoundingBox();
					resolve(geometry);
				}
			}, undefined, reject);
		});
	}

	async function loadMeshes(meshes) {
		await Promise.all(meshes.filter(function (m) { return !geometries[m.id]; }).map(async function (m) {
			geometries[m.id] = await loadMesh(m.id);
			partOfMesh[m.id] = m.part;
		}));
	}

	// Draws every part again: one InstancedMesh per mesh id, the picked part in yellow.
	function redraw() {
		drawn.forEach(function (m) { scene.remove(m); m.material.dispose(); m.dispose(); });
		drawn = [];
		const partsOfMesh = {};
		parts.forEach(function (p) { (partsOfMesh[p.mesh] = partsOfMesh[p.mesh] || []).push(p); });
		const matrix = new THREE.Matrix4();
		const colour = new THREE.Color();
		Object.keys(partsOfMesh).forEach(function (id) {
			const list = partsOfMesh[id];
			const material = new THREE.MeshStandardMaterial({ color: 0xffffff, flatShading: true, roughness: 0.75, metalness: 0.0 });
			const mesh = new THREE.InstancedMesh(geometries[id], material, list.length);
			colour.setHex(colourOf(partOfMesh[id]));
			list.forEach(function (p, i) {
				mesh.setMatrixAt(i, matrix.fromArray(p.matrix));
				mesh.setColorAt(i, picked && picked.name === p.name ? PICKED_COLOUR : colour);
			});
			mesh.instanceMatrix.needsUpdate = true;
			mesh.instanceColor.needsUpdate = true;
			mesh.userData.partNames = list.map(function (p) { return p.name; });
			scene.add(mesh);
			drawn.push(mesh);
		});
		render();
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
	function frame(box) {
		const centre = box.getCenter(new THREE.Vector3());
		const radius = Math.max(box.getSize(new THREE.Vector3()).length() / 2, 50);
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

	function showStatus(name) {
		let meshes = new Set();
		parts.forEach(function (p) { meshes.add(p.mesh); });
		statusEl.textContent = name + ': ' + parts.size + ' parts, ' + meshes.size + ' shapes';
	}

	function showProblems(problems, what) {
		problemsEl.style.display = 'block';
		problemsEl.className = 'panel' + (problems.length ? ' bad' : '');
		problemsEl.textContent = '';
		const title = document.createElement('div');
		title.textContent = problems.length ? what + ': ' + problems.length + ' problem' + (problems.length > 1 ? 's' : '')
			: what + ': nothing wrong';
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
		buttons.add.disabled = busy || !placed || !picked.ray;
		buttons.turnX.disabled = buttons.turnY.disabled = buttons.turnZ.disabled = buttons.remove.disabled = busy || !placed;
		buttons.undo.disabled = busy || !canUndo;
		buttons.check.disabled = busy;
	}

	function showPicked() {
		if (!picked || !parts.has(picked.name)) {
			picked = null;
			pickedEl.textContent = 'Click a part to pick it.';
		} else if (!parts.get(picked.name).placed) {
			pickedEl.textContent = 'Picked: ' + picked.name + ' (it comes with a joint or a plate; pick a bar to change it)';
		} else {
			pickedEl.textContent = 'Picked: ' + picked.name + (picked.ray ? '' : ' (click a face of it to add a bar there)');
		}
		updateButtons();
	}

	// Picking: a click (not a drag) on a part picks it and the face under the pointer.
	const raycaster = new THREE.Raycaster();
	let downAt = null;
	renderer.domElement.addEventListener('pointerdown', function (e) { downAt = [e.clientX, e.clientY]; });
	renderer.domElement.addEventListener('pointerup', function (e) {
		if (!downAt || Math.hypot(e.clientX - downAt[0], e.clientY - downAt[1]) > 4) return;
		const rect = renderer.domElement.getBoundingClientRect();
		const pointer = new THREE.Vector2((e.clientX - rect.left) / rect.width * 2 - 1, -(e.clientY - rect.top) / rect.height * 2 + 1);
		pickAt(pointer);
	});

	function pickAt(pointer) {
		raycaster.setFromCamera(pointer, camera);
		const hit = raycaster.intersectObjects(drawn, false)[0];
		if (!hit) {
			picked = null;
		} else {
			// the server finds the face from where this ray went into the part
			picked = { name: hit.object.userData.partNames[hit.instanceId], point: hit.point.toArray(), ray: raycaster.ray.direction.toArray() };
		}
		showPicked();
		redraw();
	}

	// Sends a click and applies the answer: removed names go, added parts come, meshes the page lacks are fetched first.
	async function send(method, path, body) {
		if (busy) return;
		busy = true;
		updateButtons();
		statusEl.textContent = 'Working…';
		try {
			const response = await fetch(path, {
				method: method,
				headers: body ? { 'Content-Type': 'application/json' } : {},
				body: body ? JSON.stringify(body) : undefined
			});
			const text = await response.text();
			let answer;
			try { answer = JSON.parse(text); } catch (e) { throw new Error('HTTP ' + response.status + ': ' + text.slice(0, 200)); }
			if (!response.ok) throw new Error(answer.error || ('HTTP ' + response.status));
			if (answer.removed) await applyChange(answer);
			else if (answer.problems) showProblems(answer.problems, 'Full check');
		} catch (e) {
			showProblems([e.message], 'Not done');
		} finally {
			busy = false;
			showStatus(structureName);
			showPicked();
		}
	}

	async function applyChange(change) {
		await loadMeshes(change.meshes);
		const gone = new Set(change.removed);
		const next = new Map();
		parts.forEach(function (p, name) { if (!gone.has(name)) next.set(name, p); });
		change.added.forEach(function (p) { next.set(p.name, p); });
		parts = next;
		canUndo = change.canUndo;
		if (picked) {
			// a part that moved keeps its pick, but its face is no longer where it was
			if (change.added.some(function (p) { return p.name === picked.name; })) picked = { name: picked.name, point: null, ray: null };
		}
		const addedPlaced = change.added.filter(function (p) { return p.placed && !gone.has(p.name); });
		if (addedPlaced.length === 1) picked = { name: addedPlaced[0].name, point: null, ray: null }; // a new bar is picked
		redraw();
		showProblems(change.problems, 'Check');
	}

	buttons.add.addEventListener('click', function () {
		if (!picked || !picked.ray) return;
		send('POST', 'api/add', { nextTo: picked.name, point: picked.point, ray: picked.ray, length: Number(lengthEl.value) });
	});
	['X', 'Y', 'Z'].forEach(function (axis) {
		buttons['turn' + axis].addEventListener('click', function () {
			if (picked) send('POST', 'api/turn', { name: picked.name, axis: axis });
		});
	});
	buttons.remove.addEventListener('click', function () {
		if (picked) send('POST', 'api/remove', { name: picked.name });
	});
	buttons.undo.addEventListener('click', function () { send('POST', 'api/undo'); });
	buttons.check.addEventListener('click', function () { send('GET', 'api/check'); });

	window.addEventListener('keydown', function (e) {
		if (e.target === lengthEl) return;
		const key = e.key.toLowerCase();
		let button = null;
		if ((e.ctrlKey || e.metaKey) && key === 'z') button = buttons.undo;
		else if (e.ctrlKey || e.metaKey || e.altKey) return;
		else if (key === 'a') button = buttons.add;
		else if (key === 'x') button = buttons.turnX;
		else if (key === 'y') button = buttons.turnY;
		else if (key === 'z') button = buttons.turnZ;
		else if (key === 'delete' || key === 'backspace') button = buttons.remove;
		else if (key === 'u') button = buttons.undo;
		if (button) {
			e.preventDefault();
			if (!button.disabled) button.click();
		}
	});

	let structureName = '';

	async function show() {
		const response = await fetch('api/structure');
		if (!response.ok) throw new Error('/api/structure: ' + response.status);
		const structure = await response.json();
		structureName = structure.name;
		await loadMeshes(structure.meshes);
		structure.parts.forEach(function (p) { parts.set(p.name, p); });
		canUndo = structure.canUndo;
		redraw();
		frame(boundingBox());
		render();
		showStatus(structureName);
		showPicked();
		window.editorReady = true;
	}

	// For tools/pictures/editor-clicks.mjs, which drives the page headless with real mouse and key events.
	window.editorTest = {
		// where the middle of a part's bounding box is drawn, in CSS pixels of the page
		screenPoint: function (name) {
			const p = parts.get(name);
			if (!p) return null;
			const box = geometries[p.mesh].boundingBox.clone().applyMatrix4(new THREE.Matrix4().fromArray(p.matrix));
			const v = box.getCenter(new THREE.Vector3()).project(camera);
			const rect = renderer.domElement.getBoundingClientRect();
			return [rect.left + (v.x + 1) / 2 * rect.width, rect.top + (1 - v.y) / 2 * rect.height];
		},
		picked: function () { return picked; },
		// a part's bounding box in mm, as drawn: [min x, y, z, max x, y, z]
		box: function (name) {
			const p = parts.get(name);
			if (!p) return null;
			const b = geometries[p.mesh].boundingBox.clone().applyMatrix4(new THREE.Matrix4().fromArray(p.matrix));
			return b.min.toArray().concat(b.max.toArray());
		},
		busy: function () { return busy; },
		parts: function () { return Array.from(parts.values()); },
		problems: function () { return problemsEl.textContent; }
	};

	show().catch(function (e) {
		statusEl.textContent = 'Could not show the structure: ' + e.message;
		console.error(e);
	});
})();
