// The SmartCubes editor's page: a thin 3D view of the structure the server keeps.
// It fetches /api/structure (every placed part: its mesh id and a 4x4 column-major matrix in mm),
// loads each distinct mesh once from /api/mesh/{id} (GLB), and draws every part as an instance of its mesh.
// The structure's z is up.
(function () {
	'use strict';

	const statusEl = document.getElementById('status');
	const viewEl = document.getElementById('view');

	// Colours by the kind of part, from the made part's name.
	function colourOf(partName) {
		if (/Clicker/.test(partName)) return 0xe8862a;   // clickers: orange
		if (/Plate/.test(partName)) return 0x3f9e6e;     // plates: green
		if (/Axle/.test(partName)) return 0xc0392b;      // axles: red
		if (/Bearing/.test(partName)) return 0x7f8c8d;   // bearings: grey
		if (/^(Cube|CrossBrick|Bar)/.test(partName)) return 0x4a78b5; // bars: blue
		return 0x8e6bb8;                                 // anything else: purple
	}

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

	function loadMesh(loader, id) {
		return new Promise(function (resolve, reject) {
			loader.load('api/mesh/' + encodeURIComponent(id), function (gltf) {
				let geometry = null;
				gltf.scene.traverse(function (o) {
					if (o.isMesh && !geometry) geometry = o.geometry;
				});
				if (!geometry) reject(new Error('no mesh in ' + id));
				else resolve(geometry);
			}, undefined, reject);
		});
	}

	// Points the camera at the whole structure, from the front left and above.
	function frame(box) {
		const centre = box.getCenter(new THREE.Vector3());
		const radius = box.getSize(new THREE.Vector3()).length() / 2;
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

	async function show() {
		const response = await fetch('api/structure');
		if (!response.ok) throw new Error('/api/structure: ' + response.status);
		const structure = await response.json();
		const loader = new THREE.GLTFLoader();

		const geometries = {};
		const partOfMesh = {};
		await Promise.all(structure.meshes.map(async function (m) {
			geometries[m.id] = await loadMesh(loader, m.id);
			partOfMesh[m.id] = m.part;
		}));

		const partsOfMesh = {};
		structure.parts.forEach(function (p) {
			(partsOfMesh[p.mesh] = partsOfMesh[p.mesh] || []).push(p);
		});

		const box = new THREE.Box3();
		const matrix = new THREE.Matrix4();
		const partBox = new THREE.Box3();
		Object.keys(partsOfMesh).forEach(function (id) {
			const geometry = geometries[id];
			geometry.computeBoundingBox();
			const parts = partsOfMesh[id];
			const material = new THREE.MeshStandardMaterial({
				color: colourOf(partOfMesh[id]), flatShading: true, roughness: 0.75, metalness: 0.0
			});
			const mesh = new THREE.InstancedMesh(geometry, material, parts.length);
			parts.forEach(function (p, i) {
				matrix.fromArray(p.matrix);
				mesh.setMatrixAt(i, matrix);
				box.union(partBox.copy(geometry.boundingBox).applyMatrix4(matrix));
			});
			mesh.instanceMatrix.needsUpdate = true;
			mesh.userData.partNames = parts.map(function (p) { return p.name; });
			scene.add(mesh);
		});

		frame(box);
		render();
		statusEl.textContent = structure.name + ': ' + structure.parts.length + ' parts, '
			+ structure.meshes.length + ' shapes';
		window.editorReady = true;
	}

	show().catch(function (e) {
		statusEl.textContent = 'Could not show the structure: ' + e.message;
		console.error(e);
	});
})();
