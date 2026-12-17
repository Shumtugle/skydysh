// A drive through the town, live in the page: the town as the game draws it, with the game's own
// shaders and in the same passes as on the phone (the sun's depth map; the sky and the boxes at the
// frame's size; the print, inked, with halftone and grain; onto the screen), seen from the driver's
// seat of the pickup going up the road out: along the street, round the great circle, between the
// two towers, over the high bridge. The town was written out once along the way on the desktop
// stand (every box that stood still there); the eye goes along it here, as fast as the page is
// told, at the hour it is told.
'use strict';

const Drive = (() => {
  const CUBE = (() => {
    const f = [
      [[1, 0, 0], [[1, -1, -1], [1, 1, -1], [1, 1, 1], [1, -1, 1]]],
      [[-1, 0, 0], [[-1, -1, 1], [-1, 1, 1], [-1, 1, -1], [-1, -1, -1]]],
      [[0, 1, 0], [[-1, 1, -1], [-1, 1, 1], [1, 1, 1], [1, 1, -1]]],
      [[0, -1, 0], [[-1, -1, 1], [-1, -1, -1], [1, -1, -1], [1, -1, 1]]],
      [[0, 0, 1], [[1, -1, 1], [1, 1, 1], [-1, 1, 1], [-1, -1, 1]]],
      [[0, 0, -1], [[-1, -1, -1], [-1, 1, -1], [1, 1, -1], [1, -1, -1]]]];
    const out = [];
    for (const [n, q] of f) for (const i of [0, 1, 2, 0, 2, 3]) out.push(...q[i], ...n);
    return new Float32Array(out);
  })();
  // the frame in frame pixels, as on the phone; the sun's depth map
  const W = 274, H = 640, SHADOW = 2048, STRIDE = 19 * 4;
  // the speeds: cruising, with the finger held down, how fast it gets there; the far plane
  const CRUISE = 12, FAST = 24, EASE = 0.9, FAR = 2800;
  // what is drawn: no farther than this; the sun's map round a point so far ahead
  const SEE = 760, SUN_AHEAD = 30;

  async function text(url) {
    const r = await fetch(url);
    if (!r.ok) throw new Error('cannot load ' + url);
    return r.text();
  }

  function program(gl, vs, fs) {
    const p = gl.createProgram();
    for (const [type, src] of [[gl.VERTEX_SHADER, vs], [gl.FRAGMENT_SHADER, fs]]) {
      const s = gl.createShader(type);
      gl.shaderSource(s, src);
      gl.compileShader(s);
      if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s));
      gl.attachShader(p, s);
    }
    gl.linkProgram(p);
    if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(p));
    return p;
  }

  function texture(gl, filter) {
    const t = gl.createTexture();
    gl.bindTexture(gl.TEXTURE_2D, t);
    for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, filter], [gl.TEXTURE_MAG_FILTER, filter],
      [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
    return t;
  }

  // the camera as the game makes it: from the eye along ahead, up's hint, focal in frame pixels
  function look(m, e, f, hint, focal) {
    let rx = hint[1] * f[2] - hint[2] * f[1], ry = hint[2] * f[0] - hint[0] * f[2], rz = hint[0] * f[1] - hint[1] * f[0];
    const rl = Math.hypot(rx, ry, rz);
    rx /= rl; ry /= rl; rz /= rl;
    const ux = f[1] * rz - f[2] * ry, uy = f[2] * rx - f[0] * rz, uz = f[0] * ry - f[1] * rx;
    const sx = 2 * focal / W, sy = 2 * focal / H, near = 0.05;
    const a = (FAR + near) / (FAR - near), b = -2 * FAR * near / (FAR - near);
    const tx = -(rx * e[0] + ry * e[1] + rz * e[2]), ty = -(ux * e[0] + uy * e[1] + uz * e[2]), tz = -(f[0] * e[0] + f[1] * e[1] + f[2] * e[2]);
    m.set([sx * rx, sy * ux, a * f[0], f[0], sx * ry, sy * uy, a * f[1], f[1], sx * rz, sy * uz, a * f[2], f[2], sx * tx, sy * ty, a * tz + b, tz]);
    return [[rx, ry, rz], [ux, uy, uz]];
  }

  // the sun's depth map: its frame looking along -d, round (cx, cy, cz), so wide, high and deep
  function sun(m, d, c, across, upDown, depth) {
    const fx = -d[0], fy = -d[1], fz = -d[2];
    let rx = fz, rz = -fx;
    const rl = Math.hypot(rx, rz) || 1;
    rx /= rl; rz /= rl;
    const ry = 0, ux = fy * rz - fz * ry, uy = fz * rx - fx * rz, uz = fx * ry - fy * rx;
    const ex = c[0] - fx * depth * 0.5, ey = c[1] - fy * depth * 0.5, ez = c[2] - fz * depth * 0.5;
    const s = 2 / across, t = 2 / upDown, k = 2 / depth;
    m.set([s * rx, t * ux, k * fx, 0, s * ry, t * uy, k * fy, 0, s * rz, t * uz, k * fz, 0,
      -s * (rx * ex + ry * ey + rz * ez), -t * (ux * ex + uy * ey + uz * ez), -k * (fx * ex + fy * ey + fz * ez) - 1, 1]);
  }

  async function start(canvas, base, ui) {
    const gl = canvas.getContext('webgl2', { antialias: false, alpha: false });
    if (!gl) throw new Error('no webgl2');
    const [meta, town] = await Promise.all([fetch(base + 'drive.json').then(r => r.json()),
      fetch(base + 'town.bin').then(r => { if (!r.ok) throw new Error('no town'); return r.arrayBuffer(); })]);
    const src = {};
    await Promise.all(['box.vert', 'box.frag', 'shadow.vert', 'shadow.frag', 'full.vert', 'sky.frag', 'ink.frag', 'blit.frag']
      .map(async n => { src[n] = await text(base + 'shaders/' + n); }));
    const boxP = program(gl, src['box.vert'], src['box.frag']);
    const shadowP = program(gl, src['shadow.vert'], src['shadow.frag']);
    const skyP = program(gl, src['full.vert'], src['sky.frag']);
    const inkP = program(gl, src['full.vert'], src['ink.frag']);
    const blitP = program(gl, src['full.vert'], src['blit.frag']);
    const sphere = t => t.replace('\n', '\n#define SPHERE\n');
    const ballP = program(gl, sphere(src['box.vert']), sphere(src['box.frag']));
    const ballShadowP = program(gl, sphere(src['shadow.vert']), sphere(src['shadow.frag']));
    const U = new Map();
    const u = (p, n) => {
      let m = U.get(p);
      if (!m) U.set(p, m = new Map());
      if (!m.has(n)) m.set(n, gl.getUniformLocation(p, n));
      return m.get(n);
    };

    // the cars' painted skins and where each lies in the sheet
    const carMap = new Float32Array(42 * 4);
    for (let k = 35; k < 42; k++) carMap.set([0.5, 0.5, 0.5, 1], k * 4);
    const carTex = gl.createTexture();
    gl.bindTexture(gl.TEXTURE_2D, carTex);
    try {
      const nums = (await text(base + 'cars.txt')).trim().split(/\s+/).map(Number);
      const img = await createImageBitmap(await (await fetch(base + 'cars.png')).blob(), { premultiplyAlpha: 'none', colorSpaceConversion: 'none' });
      gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, gl.RGBA, gl.UNSIGNED_BYTE, img);
      if (nums.length === carMap.length) carMap.set(nums);
    } catch (e) {
      gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, 1, 1, 0, gl.RGBA, gl.UNSIGNED_BYTE, new Uint8Array([128, 128, 128, 255]));
    }
    gl.generateMipmap(gl.TEXTURE_2D);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);

    // the cube; the town's boxes and balls in one buffer, read from wherever a run of cells starts;
    // her fists on the wheel in a little buffer of their own, moved with the pickup every frame
    const cube = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, cube);
    gl.bufferData(gl.ARRAY_BUFFER, CUBE, gl.STATIC_DRAW);
    const townBuf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, townBuf);
    gl.bufferData(gl.ARRAY_BUFFER, town, gl.STATIC_DRAW);
    const hands = new Float32Array(meta.hands), handN = hands.length / 19, handNow = new Float32Array(hands.length);
    const handBuf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, handBuf);
    gl.bufferData(gl.ARRAY_BUFFER, handNow, gl.DYNAMIC_DRAW);
    const vao = gl.createVertexArray();
    gl.bindVertexArray(vao);
    gl.bindBuffer(gl.ARRAY_BUFFER, cube);
    gl.enableVertexAttribArray(0);
    gl.vertexAttribPointer(0, 3, gl.FLOAT, false, 24, 0);
    gl.enableVertexAttribArray(1);
    gl.vertexAttribPointer(1, 3, gl.FLOAT, false, 24, 12);
    for (let l = 2; l <= 7; l++) {
      gl.enableVertexAttribArray(l);
      gl.vertexAttribDivisor(l, 1);
    }
    const ATTR = [[2, 3, 0], [3, 3, 3], [4, 3, 6], [5, 3, 9], [6, 3, 12], [7, 4, 15]];
    const point = (buf, first) => {
      gl.bindBuffer(gl.ARRAY_BUFFER, buf);
      for (const [l, n, o] of ATTR) gl.vertexAttribPointer(l, n, gl.FLOAT, false, STRIDE, first * STRIDE + o * 4);
    };
    const empty = gl.createVertexArray();

    // runs of cells to draw: the town's boxes, the balls after them in the buffer
    const cells = meta.cells.map(c => ({ x: c[0], z: c[1], first: c[2], n: c[3], always: c[4] }));
    const ballCells = meta.ballCells.map(c => ({ x: c[0], z: c[1], first: meta.boxes + c[2], n: c[3], always: c[4] }));
    const runs = (list, keep) => {
      const out = [];
      for (const c of list) {
        if (!(c.always || keep(c))) continue;
        const last = out[out.length - 1];
        if (last && last[0] + last[1] === c.first) last[1] += c.n;
        else out.push([c.first, c.n]);
      }
      return out;
    };
    const drawRuns = rs => {
      for (const [first, n] of rs) {
        point(townBuf, first);
        gl.drawArraysInstanced(gl.TRIANGLES, 0, 36, n);
      }
    };

    // the targets: the sun's map, the scene with its depth, the print
    const shadowTex = gl.createTexture();
    gl.bindTexture(gl.TEXTURE_2D, shadowTex);
    gl.texStorage2D(gl.TEXTURE_2D, 1, gl.DEPTH_COMPONENT24, SHADOW, SHADOW);
    for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE],
      [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE], [gl.TEXTURE_COMPARE_MODE, gl.COMPARE_REF_TO_TEXTURE], [gl.TEXTURE_COMPARE_FUNC, gl.LEQUAL]])
      gl.texParameteri(gl.TEXTURE_2D, k, v);
    const shadowFb = gl.createFramebuffer();
    gl.bindFramebuffer(gl.FRAMEBUFFER, shadowFb);
    gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.DEPTH_ATTACHMENT, gl.TEXTURE_2D, shadowTex, 0);
    gl.drawBuffers([gl.NONE]);
    gl.readBuffer(gl.NONE);
    let SW = 0, SH = 0, q = 0, sceneTex, depthTex, printTex, sceneFb, printFb;
    const targets = nq => {
      if (nq === q) return;
      q = nq;
      SW = Math.round(W * q);
      SH = Math.round(H * q);
      for (const t of [sceneTex, depthTex, printTex]) if (t) gl.deleteTexture(t);
      sceneTex = texture(gl, gl.NEAREST);
      gl.texStorage2D(gl.TEXTURE_2D, 1, gl.RGBA8, SW, SH);
      depthTex = texture(gl, gl.NEAREST);
      gl.texStorage2D(gl.TEXTURE_2D, 1, gl.DEPTH_COMPONENT24, SW, SH);
      printTex = texture(gl, gl.LINEAR);
      gl.texStorage2D(gl.TEXTURE_2D, 1, gl.RGBA8, SW, SH);
      sceneFb = sceneFb || gl.createFramebuffer();
      gl.bindFramebuffer(gl.FRAMEBUFFER, sceneFb);
      gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, sceneTex, 0);
      gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.DEPTH_ATTACHMENT, gl.TEXTURE_2D, depthTex, 0);
      printFb = printFb || gl.createFramebuffer();
      gl.bindFramebuffer(gl.FRAMEBUFFER, printFb);
      gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, printTex, 0);
    };
    targets(2);
    // the flat layer and the rest over the print: nothing here, the page has its own
    const blank = texture(gl, gl.NEAREST);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, 1, 1, 0, gl.RGBA, gl.UNSIGNED_BYTE, new Uint8Array(4));

    // the way, a point a meter; the hours' light, eased between
    const path = meta.path, N = path.length / 3;
    const at = (s, out) => {
      s = Math.max(0, Math.min(N - 1.001, s));
      const i = Math.floor(s), t = s - i;
      for (let k = 0; k < 3; k++) out[k] = path[i * 3 + k] + (path[i * 3 + 3 + k] - path[i * 3 + k]) * t;
      return out;
    };
    const hourKeys = Object.keys(meta.hours).map(Number).sort((a, b) => a - b);
    const light = h => {
      let i = 0;
      while (i < hourKeys.length - 2 && h >= hourKeys[i + 1]) i++;
      const a = meta.hours[hourKeys[i]], b = meta.hours[hourKeys[i + 1]];
      const t = Math.max(0, Math.min(1, (h - hourKeys[i]) / (hourKeys[i + 1] - hourKeys[i])));
      const o = {};
      for (const k in a) o[k] = Array.isArray(a[k]) ? a[k].map((v, j) => v + (b[k][j] - v) * t) : a[k] + (b[k] - a[k]) * t;
      return o;
    };

    const state = { s: 0, v: CRUISE, hold: false, hour: ui.hour || 45, fade: 0, lead: 0 };
    const viewProj = new Float32Array(16), lightProj = new Float32Array(16);
    const p0 = [0, 0, 0], p1 = [0, 0, 0], pa = [0, 0, 0], pb = [0, 0, 0];
    let last = performance.now(), slow = 0, fast = 0, running = true;

    function frame(now) {
      if (!running) return;
      const dt = Math.min(0.05, (now - last) / 1000);
      last = now;
      // the pace: so fast, the finger held or not; on to the way's end, then from its start again
      state.v += ((state.hold ? FAST : CRUISE) - state.v) * Math.min(1, dt * EASE);
      state.s += state.v * dt;
      if (state.s > N - 8) {
        state.fade = Math.min(1, state.fade + dt * 2);
        if (state.fade >= 1) state.s = 0;
      } else state.fade = Math.max(0, state.fade - dt * 2);

      // the pickup: where it is, its heading, its nose up or down the slope
      at(state.s, p0);
      at(state.s - 2, pa);
      at(state.s + 2, pb);
      const heading = Math.atan2(pb[0] - pa[0], pb[2] - pa[2]);
      at(state.s - 3, pa);
      at(state.s + 3, pb);
      const pitch = Math.atan2(pb[1] - pa[1], Math.hypot(pb[0] - pa[0], pb[2] - pa[2]));
      // the head leads a little into a bend
      at(state.s + 9, p1);
      const ahead = Math.atan2(p1[0] - p0[0], p1[2] - p0[2]);
      let bend = ahead - heading;
      while (bend > Math.PI) bend -= 2 * Math.PI;
      while (bend < -Math.PI) bend += 2 * Math.PI;
      state.lead += (bend * 0.8 - state.lead) * Math.min(1, dt * 4);
      const ch = Math.cos(heading), sh = Math.sin(heading), cp = Math.cos(pitch), sp = Math.sin(pitch);
      const Z = [sh * cp, sp, ch * cp], X = [ch, 0, -sh], Y = [Z[1] * X[2] - Z[2] * X[1], Z[2] * X[0] - Z[0] * X[2], Z[0] * X[1] - Z[1] * X[0]];
      const turn = (v, o) => [o[0] + X[0] * v[0] + Y[0] * v[1] + Z[0] * v[2], o[1] + X[1] * v[0] + Y[1] * v[1] + Z[1] * v[2], o[2] + X[2] * v[0] + Y[2] * v[1] + Z[2] * v[2]];
      const eye = turn(meta.eye, p0);
      const lp = meta.pitch, ly = state.lead;
      const dir = turn([Math.sin(ly) * Math.cos(lp), Math.sin(lp), Math.cos(ly) * Math.cos(lp)], [0, 0, 0]);
      const [right, up] = look(viewProj, eye, dir, Y, W * meta.focalPerW);
      for (let i = 0; i < handN; i++) {
        const o = i * 19;
        const c = turn([hands[o], hands[o + 1], hands[o + 2]], p0);
        handNow.set(c, o);
        handNow.set(hands.subarray(o + 3, o + 6), o + 3);
        for (let k = 0; k < 3; k++) handNow.set(turn([hands[o + 6 + k * 3], hands[o + 7 + k * 3], hands[o + 8 + k * 3]], [0, 0, 0]), o + 6 + k * 3);
        handNow.set(hands.subarray(o + 15, o + 19), o + 15);
      }
      gl.bindBuffer(gl.ARRAY_BUFFER, handBuf);
      gl.bufferSubData(gl.ARRAY_BUFFER, 0, handNow);

      const L = light(state.hour);
      const fx = Math.sin(heading), fz = Math.cos(heading);
      const sc = [p0[0] + fx * SUN_AHEAD, p0[1] + 6, p0[2] + fz * SUN_AHEAD];
      sun(lightProj, L.sun, sc, 110, 70, 170);
      const time = now / 1000;

      // what is seen: cells ahead and about, not too far; what casts on what is near
      const ax = dir[0] / (Math.hypot(dir[0], dir[2]) || 1), az = dir[2] / (Math.hypot(dir[0], dir[2]) || 1);
      const seen = c => {
        const dx = c.x - eye[0], dz = c.z - eye[2], d = Math.hypot(dx, dz);
        if (d > SEE + 46) return false;
        const fwd = dx * ax + dz * az, side = Math.abs(dx * az - dz * ax);
        return fwd > -60 && side < fwd * 0.8 + 70;
      };
      const shaded = c => Math.hypot(c.x - sc[0], c.z - sc[2]) < 140;

      gl.enable(gl.DEPTH_TEST);
      gl.disable(gl.CULL_FACE);
      // 1. the sun's depth map
      gl.bindFramebuffer(gl.FRAMEBUFFER, shadowFb);
      gl.viewport(0, 0, SHADOW, SHADOW);
      gl.clear(gl.DEPTH_BUFFER_BIT);
      gl.useProgram(shadowP);
      gl.uniformMatrix4fv(u(shadowP, 'uLight'), false, lightProj);
      gl.bindVertexArray(vao);
      drawRuns(runs(cells, shaded));
      point(handBuf, 0);
      gl.drawArraysInstanced(gl.TRIANGLES, 0, 36, handN);
      gl.useProgram(ballShadowP);
      gl.uniformMatrix4fv(u(ballShadowP, 'uLight'), false, lightProj);
      gl.uniform3fv(u(ballShadowP, 'uSun'), L.sun);
      drawRuns(runs(ballCells, shaded));

      const lit = p => {
        gl.useProgram(p);
        gl.uniformMatrix4fv(u(p, 'uViewProj'), false, viewProj);
        gl.uniformMatrix4fv(u(p, 'uLight'), false, lightProj);
        gl.activeTexture(gl.TEXTURE0);
        gl.bindTexture(gl.TEXTURE_2D, shadowTex);
        gl.uniform1i(u(p, 'uShadow'), 0);
        gl.uniform1f(u(p, 'uShadowTexel'), 1 / SHADOW);
        gl.uniform3fv(u(p, 'uSun'), L.sun);
        gl.uniform3fv(u(p, 'uSunColor'), L.sunColor);
        gl.uniform3fv(u(p, 'uAmbSky'), L.ambientSky);
        gl.uniform3fv(u(p, 'uAmbGround'), L.ambientGround);
        gl.uniform3fv(u(p, 'uEye'), eye);
        gl.uniform3fv(u(p, 'uFog'), L.fog);
        gl.uniform1f(u(p, 'uFogStart'), L.fogStart);
        gl.uniform1f(u(p, 'uFogScale'), L.fogScale);
        gl.uniform1f(u(p, 'uTime'), time);
        gl.uniform1f(u(p, 'uNight'), L.night);
        for (const n of ['uFire', 'uHall', 'uSpot', 'uBeam', 'uHold0', 'uHold1']) gl.uniform4f(u(p, n), 0, 0, 0, 0);
        gl.uniform1f(u(p, 'uDark'), 0);
        gl.activeTexture(gl.TEXTURE4);
        gl.bindTexture(gl.TEXTURE_2D, carTex);
        gl.activeTexture(gl.TEXTURE0);
        gl.uniform1i(u(p, 'uCars'), 4);
        gl.uniform4fv(u(p, 'uCarMap'), carMap);
      };

      // 2. the sky, then the boxes, at the drawing size
      gl.bindFramebuffer(gl.FRAMEBUFFER, sceneFb);
      gl.viewport(0, 0, SW, SH);
      gl.clearColor(0, 0, 0, 0);
      gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
      gl.disable(gl.DEPTH_TEST);
      gl.useProgram(skyP);
      gl.uniform3fv(u(skyP, 'uRight'), right);
      gl.uniform3fv(u(skyP, 'uUp'), up);
      gl.uniform3fv(u(skyP, 'uAhead'), dir);
      gl.uniform2f(u(skyP, 'uFrame'), SW, SH);
      gl.uniform1f(u(skyP, 'uFocal'), W * meta.focalPerW * q);
      gl.uniform1f(u(skyP, 'uScale'), q);
      gl.uniform3fv(u(skyP, 'uTop'), L.skyTop);
      gl.uniform3fv(u(skyP, 'uHorizon'), L.skyHorizon);
      gl.uniform3fv(u(skyP, 'uGlow'), L.skyGlow);
      gl.uniform3fv(u(skyP, 'uSun'), L.sun);
      gl.uniform1f(u(skyP, 'uTime'), time);
      gl.uniform1f(u(skyP, 'uNight'), L.night);
      gl.uniform1f(u(skyP, 'uDark'), 0);
      gl.uniform1i(u(skyP, 'uFlyN'), 0);
      gl.bindVertexArray(empty);
      gl.drawArrays(gl.TRIANGLES, 0, 3);
      gl.enable(gl.DEPTH_TEST);
      lit(boxP);
      gl.bindVertexArray(vao);
      drawRuns(runs(cells, seen));
      point(handBuf, 0);
      gl.drawArraysInstanced(gl.TRIANGLES, 0, 36, handN);
      lit(ballP);
      gl.uniform1f(u(ballP, 'uClear'), 0);
      const br = runs(ballCells, seen);
      drawRuns(br);
      gl.uniform1f(u(ballP, 'uClear'), 1);
      gl.enable(gl.BLEND);
      gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
      gl.depthMask(false);
      gl.colorMask(true, true, true, false);
      drawRuns(br);
      gl.colorMask(true, true, true, true);
      gl.depthMask(true);
      gl.disable(gl.BLEND);

      // 3. the print
      gl.bindFramebuffer(gl.FRAMEBUFFER, printFb);
      gl.viewport(0, 0, SW, SH);
      gl.disable(gl.DEPTH_TEST);
      gl.useProgram(inkP);
      gl.activeTexture(gl.TEXTURE0);
      gl.bindTexture(gl.TEXTURE_2D, sceneTex);
      gl.uniform1i(u(inkP, 'uScene'), 0);
      gl.activeTexture(gl.TEXTURE3);
      gl.bindTexture(gl.TEXTURE_2D, depthTex);
      gl.uniform1i(u(inkP, 'uDepth'), 3);
      gl.uniform3fv(u(inkP, 'uGrade'), L.grade);
      gl.uniform1f(u(inkP, 'uScale'), q);
      gl.uniform1f(u(inkP, 'uNight'), L.night);
      gl.uniform4f(u(inkP, 'uHalo'), 0, 0, 0, 0);
      gl.uniform1f(u(inkP, 'uHaloDepth'), 0);
      gl.uniform3f(u(inkP, 'uHaloColor'), 0, 0, 0);
      gl.bindVertexArray(empty);
      gl.drawArrays(gl.TRIANGLES, 0, 3);

      // 4. onto the screen
      const cw = canvas.width, ch2 = canvas.height;
      gl.bindFramebuffer(gl.FRAMEBUFFER, null);
      gl.viewport(0, 0, cw, ch2);
      gl.useProgram(blitP);
      gl.activeTexture(gl.TEXTURE0);
      gl.bindTexture(gl.TEXTURE_2D, printTex);
      gl.uniform1i(u(blitP, 'uPrint'), 0);
      for (const [unit, name] of [[1, 'uFlat'], [2, 'uHud'], [3, 'uBadges']]) {
        gl.activeTexture(gl.TEXTURE0 + unit);
        gl.bindTexture(gl.TEXTURE_2D, blank);
        gl.uniform1i(u(blitP, name), unit);
      }
      gl.uniform1f(u(blitP, 'uHudRows'), 0);
      gl.uniform1i(u(blitP, 'uBadgeN'), 0);
      gl.uniform2f(u(blitP, 'uFrameSize'), W, H);
      gl.uniform2f(u(blitP, 'uScreen'), cw, ch2);
      gl.uniform1f(u(blitP, 'uScale'), cw / W);
      gl.uniform1f(u(blitP, 'uTime'), time);
      gl.uniform4f(u(blitP, 'uTube'), 0, 0, 0, 0);
      gl.uniform4f(u(blitP, 'uRing'), 0, 0, 0, 0);
      gl.uniform3f(u(blitP, 'uFinger'), 0, 0, 0);
      gl.uniform1i(u(blitP, 'uTrailN'), 0);
      gl.bindVertexArray(empty);
      gl.drawArrays(gl.TRIANGLES, 0, 3);

      if (ui.onFrame) ui.onFrame(state);
      // too slow for this screen: drawn smaller; it keeps up again: back up
      if (dt > 0.045) { slow++; fast = 0; } else if (dt < 0.02) { fast++; slow = 0; }
      if (slow > 40 && q > 1) { targets(q > 1.5 ? 1.5 : 1); slow = 0; }
      if (fast > 240 && q < 2) { targets(q < 1.5 ? 1.5 : 2); fast = 0; }
      requestAnimationFrame(frame);
    }

    const api = {
      state,
      hold(on) { state.hold = on; },
      hour(h) { state.hour = h; },
      stop() { running = false; },
      resume() { if (!running) { running = true; last = performance.now(); requestAnimationFrame(frame); } },
      // for checking: one frame drawn at once, so far along, at this hour
      at(s, h) { state.s = s; state.hour = h; },
      quality(n) { targets(n); }
    };
    requestAnimationFrame(frame);
    return api;
  }

  return { start };
})();
