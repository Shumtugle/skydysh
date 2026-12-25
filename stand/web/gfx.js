// The desktop stand's renderer: draws a frame the world wrote out (its draw list as JSON and
// its flat layer as a picture) with the same shaders and in the same passes as the phone:
// the sun's depth map; the sky and the boxes at the screen's size, the depth kept; then onto
// the screen, inked, with halftone and grain, the flat layer and the aim over it. Balls go
// after the boxes in each pass, with the same shaders built for them.
'use strict';

const CUBE = (() => {
  // the unit cube, -1..1: six faces, two triangles each, position and normal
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

const SHADOW_SIZE = 2048;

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

// the cars' painted skins (cars.png) and where each car's views lie in it (cars.txt), as on the
// phone; without them, one grey texel, so the cars come out in their paint
async function skins(gl, dir) {
  const map = new Float32Array(42 * 4);
  for (let k = 35; k < 42; k++) map.set([0.5, 0.5, 0.5, 1], k * 4);
  const tex = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, tex);
  gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, false);
  try {
    const nums = (await text(dir + 'cars.txt')).trim().split(/\s+/).map(Number);
    const r = await fetch(dir + 'cars.png');
    if (!r.ok || nums.length !== map.length) throw new Error('no skins');
    const img = await createImageBitmap(await r.blob(), { premultiplyAlpha: 'none', colorSpaceConversion: 'none' });
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, gl.RGBA, gl.UNSIGNED_BYTE, img);
    map.set(nums);
  } catch (e) {
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, 1, 1, 0, gl.RGBA, gl.UNSIGNED_BYTE, new Uint8Array([128, 128, 128, 255]));
  }
  gl.generateMipmap(gl.TEXTURE_2D);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
  return { tex, map };
}

// the people's meshes (folk.bin, see FolkPack) into one buffer of corners and one of indices, and
// their shared picture into a texture; null if the game has none
async function meshes(gl, dir) {
  const r = await fetch(dir + 'folk.bin');
  if (!r.ok) return null;
  const b = await r.arrayBuffer(), v = new DataView(b);
  if (String.fromCharCode(v.getUint8(0), v.getUint8(1), v.getUint8(2), v.getUint8(3)) !== 'FOLK') return null;
  const n = v.getInt32(8, true);
  let o = 20;
  const models = [];
  let corners = 0, indices = 0;
  for (let m = 0; m < n; m++) {
    const V = v.getInt32(o + 8, true), I = v.getInt32(o + 12, true);
    o += 16;
    models.push({ V, I, at: o });
    o += V * 40 + I * 2;
    corners += V;
    indices += I;
  }
  const verts = new ArrayBuffer(corners * 40), vv = new DataView(verts), idx = new Uint16Array(indices);
  const first = [], count = [];
  let base = 0, at = 0;
  for (const md of models) {
    for (let c = 0; c < md.V; c++) {
      for (let k = 0; k < 8; k++) vv.setFloat32(((base + c) * 40) + k * 4, v.getFloat32(md.at + (c * 8 + k) * 4, true), true);
      for (let k = 0; k < 4; k++) {
        vv.setUint8((base + c) * 40 + 32 + k, v.getUint8(md.at + md.V * 32 + c * 4 + k));
        vv.setUint8((base + c) * 40 + 36 + k, v.getUint8(md.at + md.V * 36 + c * 4 + k));
      }
    }
    first.push(at);
    count.push(md.I);
    for (let i = 0; i < md.I; i++) idx[at + i] = v.getUint16(md.at + md.V * 40 + i * 2, true) + base;
    base += md.V;
    at += md.I;
  }
  const vao = gl.createVertexArray();
  gl.bindVertexArray(vao);
  const buf = gl.createBuffer();
  gl.bindBuffer(gl.ARRAY_BUFFER, buf);
  gl.bufferData(gl.ARRAY_BUFFER, verts, gl.STATIC_DRAW);
  for (const [loc, size, type, norm, off] of [[0, 3, gl.FLOAT, false, 0], [1, 3, gl.FLOAT, false, 12], [2, 2, gl.FLOAT, false, 24],
    [3, 4, gl.UNSIGNED_BYTE, false, 32], [4, 4, gl.UNSIGNED_BYTE, true, 36]]) {
    gl.enableVertexAttribArray(loc);
    gl.vertexAttribPointer(loc, size, type, norm, 40, off);
  }
  const ib = gl.createBuffer();
  gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, ib);
  gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, idx, gl.STATIC_DRAW);
  gl.bindVertexArray(null);
  const img = new Image();
  img.src = dir + 'folk.png';
  await img.decode();
  const tex = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, tex);
  gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, false);
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, gl.RGBA, gl.UNSIGNED_BYTE, img);
  gl.generateMipmap(gl.TEXTURE_2D);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
  return { vao, first, count, tex };
}

// the people of the frame, one draw each, with program p (in use and made ready)
function people(gl, p, frame, folk) {
  if (!folk || !frame.folkN) return;
  const u = n => gl.getUniformLocation(p, n), f = frame.folk, PERSON = 6 + 23 * 7;
  gl.bindVertexArray(folk.vao);
  for (let i = 0; i < frame.folkN; i++) {
    const o = i * PERSON, m = f[o] | 0;
    if (m < 0 || m >= folk.first.length) continue;
    const q = new Float32Array(23 * 4), t = new Float32Array(23 * 3);
    for (let b = 0; b < 23; b++) {
      const k = o + 6 + b * 7;
      q.set(f.slice(k, k + 4), b * 4);
      t.set(f.slice(k + 4, k + 7), b * 3);
    }
    gl.uniform4fv(u('uBoneQ'), q);
    gl.uniform3fv(u('uBoneT'), t);
    gl.uniform4f(u('uPlace'), f[o + 1], f[o + 2], f[o + 3], f[o + 4]);
    gl.uniform1f(u('uSize'), f[o + 5]);
    const id = u('uIdent');
    if (id) gl.uniform1f(id, (1 + ((i * 37 + m * 11) % 254)) / 255);
    gl.drawElements(gl.TRIANGLES, folk.count[m], gl.UNSIGNED_SHORT, folk.first[m] * 2);
  }
  gl.bindVertexArray(null);
}

// the smoke of the frame over all that is drawn, as on the phone: tested against the depth, not
// written to it, the farthest puff first (the world has sorted them)
async function puffs(gl, src, frame, dir) {
  const n = frame.puffN || 0;
  if (!n) return;
  const p = program(gl, src['smoke.vert'], src['smoke.frag']), u = k => gl.getUniformLocation(p, k);
  const r = await fetch(dir + 'smoke.png');
  if (!r.ok) return;
  const img = await createImageBitmap(await r.blob(), { premultiplyAlpha: 'premultiply', colorSpaceConversion: 'none' });
  gl.activeTexture(gl.TEXTURE0);
  const tex = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, tex);
  gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, false);
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, gl.RGBA, gl.UNSIGNED_BYTE, img);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAX_LEVEL, 4);
  gl.generateMipmap(gl.TEXTURE_2D);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
  gl.bindVertexArray(gl.createVertexArray());
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
  gl.enableVertexAttribArray(0);
  gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 8, 0);
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(frame.puffs), gl.STATIC_DRAW);
  for (let k = 0; k < 4; k++) {
    gl.enableVertexAttribArray(k + 1);
    gl.vertexAttribPointer(k + 1, 4, gl.FLOAT, false, 64, k * 16);
    gl.vertexAttribDivisor(k + 1, 1);
  }
  gl.useProgram(p);
  gl.uniformMatrix4fv(u('uViewProj'), false, frame.viewProj);
  for (const [k, v] of [['uRight', 'right'], ['uUp', 'up'], ['uAhead', 'ahead'], ['uEye', 'eye'], ['uSun', 'sun'], ['uSunColor', 'sunColor'],
    ['uAmbSky', 'ambientSky'], ['uAmbGround', 'ambientGround'], ['uFog', 'fog']]) gl.uniform3fv(u(k), frame[v]);
  gl.uniform1f(u('uFogStart'), frame.fogStart);
  gl.uniform1f(u('uFogScale'), frame.fogScale);
  gl.uniform1f(u('uTime'), frame.time || 0);
  gl.uniform1i(u('uSmoke'), 0);
  gl.enable(gl.BLEND);
  gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
  gl.depthMask(false);
  gl.colorMask(true, true, true, false);
  gl.drawArraysInstanced(gl.TRIANGLE_STRIP, 0, 4, n);
  gl.colorMask(true, true, true, true);
  gl.depthMask(true);
  gl.disable(gl.BLEND);
  gl.bindVertexArray(null);
}

async function render(canvas, frame, flatImage, scale, shaderDir, hudImage, q, badgesImage) {
  const W = frame.w, H = frame.h;
  canvas.width = W * scale;
  canvas.height = H * scale;
  const gl = canvas.getContext('webgl2', { antialias: false, preserveDrawingBuffer: true });
  if (!gl) throw new Error('no webgl2');
  const src = {};
  for (const n of ['box.vert', 'box.frag', 'shadow.vert', 'shadow.frag', 'full.vert', 'sky.frag', 'ink.frag', 'blit.frag',
    'mesh.vert', 'mesh.frag', 'meshshadow.frag', 'smoke.vert', 'smoke.frag'])
    src[n] = await text(shaderDir + n);
  const boxP = program(gl, src['box.vert'], src['box.frag']);
  const shadowP = program(gl, src['shadow.vert'], src['shadow.frag']);
  const skyP = program(gl, src['full.vert'], src['sky.frag']);
  const inkP = program(gl, src['full.vert'], src['ink.frag']);
  const blitP = program(gl, src['full.vert'], src['blit.frag']);
  // the same shader, built for balls
  const sphere = t => t.replace('\n', '\n#define SPHERE\n');
  const ballP = program(gl, sphere(src['box.vert']), sphere(src['box.frag']));
  const ballShadowP = program(gl, sphere(src['shadow.vert']), sphere(src['shadow.frag']));
  const meshP = program(gl, src['mesh.vert'], src['mesh.frag']);
  const meshShadowP = program(gl, src['mesh.vert'].replace('\n', '\n#define SHADOW\n'), src['meshshadow.frag']);
  // the town's people as meshes, when the frame has any and the game has them (next to the shaders)
  const folk = (frame.folkN || 0) > 0 ? await meshes(gl, shaderDir + '../') : null;
  const cars = await skins(gl, shaderDir + '../');

  // the cube and the instances: the boxes, and the balls apart
  const cube = gl.createBuffer();
  gl.bindBuffer(gl.ARRAY_BUFFER, cube);
  gl.bufferData(gl.ARRAY_BUFFER, CUBE, gl.STATIC_DRAW);
  const instances = data => {
    const a = gl.createVertexArray();
    gl.bindVertexArray(a);
    gl.bindBuffer(gl.ARRAY_BUFFER, cube);
    gl.enableVertexAttribArray(0);
    gl.vertexAttribPointer(0, 3, gl.FLOAT, false, 24, 0);
    gl.enableVertexAttribArray(1);
    gl.vertexAttribPointer(1, 3, gl.FLOAT, false, 24, 12);
    const inst = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, inst);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(data.length ? data : [0]), gl.STATIC_DRAW);
    const stride = 19 * 4;
    for (const [loc, size, off] of [[2, 3, 0], [3, 3, 3], [4, 3, 6], [5, 3, 9], [6, 3, 12], [7, 4, 15]]) {
      gl.enableVertexAttribArray(loc);
      gl.vertexAttribPointer(loc, size, gl.FLOAT, false, stride, off * 4);
      gl.vertexAttribDivisor(loc, 1);
    }
    return a;
  };
  const vao = instances(frame.boxes);
  const ballVao = instances(frame.balls || []);
  const nb = frame.ballCount || 0;
  const empty = gl.createVertexArray();

  // the sun's depth map
  const shadowTex = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, shadowTex);
  gl.texStorage2D(gl.TEXTURE_2D, 1, gl.DEPTH_COMPONENT24, SHADOW_SIZE, SHADOW_SIZE);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_COMPARE_MODE, gl.COMPARE_REF_TO_TEXTURE);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_COMPARE_FUNC, gl.LEQUAL);
  const shadowFb = gl.createFramebuffer();
  gl.bindFramebuffer(gl.FRAMEBUFFER, shadowFb);
  gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.DEPTH_ATTACHMENT, gl.TEXTURE_2D, shadowTex, 0);
  gl.drawBuffers([gl.NONE]);
  gl.readBuffer(gl.NONE);

  // the drawn scene, at the drawing size (q drawn pixels to a frame pixel, as the phone settles
  // on): colour with what each pixel belongs to, and depth
  q = Math.max(1, Math.min(q || 2, scale));
  const SW = Math.round(W * q), SH = Math.round(H * q), DS = SW / W;
  const sceneTex = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, sceneTex);
  gl.texStorage2D(gl.TEXTURE_2D, 1, gl.RGBA8, SW, SH);
  for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.NEAREST], [gl.TEXTURE_MAG_FILTER, gl.NEAREST],
    [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
  const depthTex = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, depthTex);
  gl.texStorage2D(gl.TEXTURE_2D, 1, gl.DEPTH_COMPONENT24, SW, SH);
  for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.NEAREST], [gl.TEXTURE_MAG_FILTER, gl.NEAREST],
    [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
  const sceneFb = gl.createFramebuffer();
  gl.bindFramebuffer(gl.FRAMEBUFFER, sceneFb);
  gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, sceneTex, 0);
  gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.DEPTH_ATTACHMENT, gl.TEXTURE_2D, depthTex, 0);
  // the print: grade, dots and ink at the drawing size, scaled up smoothly
  const printTex = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, printTex);
  gl.texStorage2D(gl.TEXTURE_2D, 1, gl.RGBA8, SW, SH);
  for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR],
    [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
  const printFb = gl.createFramebuffer();
  gl.bindFramebuffer(gl.FRAMEBUFFER, printFb);
  gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, printTex, 0);

  // the flat layer: row by row from the top, as the phone uploads it
  const flatTex = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, flatTex);
  gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, false);
  gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false);
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, gl.RGBA, gl.UNSIGNED_BYTE, flatImage);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.NEAREST);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.NEAREST);

  // the fine layer over the top (the crest), premultiplied, smooth
  const hudTex = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, hudTex);
  if (hudImage) {
    gl.pixelStorei(gl.UNPACK_COLORSPACE_CONVERSION_WEBGL, gl.NONE);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, gl.RGBA, gl.UNSIGNED_BYTE, hudImage);
  } else gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, 1, 1, 0, gl.RGBA, gl.UNSIGNED_BYTE, new Uint8Array(4));
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);

  const u = (p, n) => gl.getUniformLocation(p, n);
  gl.enable(gl.DEPTH_TEST);
  gl.disable(gl.CULL_FACE);

  // 1. the sun's depth map
  gl.bindFramebuffer(gl.FRAMEBUFFER, shadowFb);
  gl.viewport(0, 0, SHADOW_SIZE, SHADOW_SIZE);
  gl.clear(gl.DEPTH_BUFFER_BIT);
  gl.useProgram(shadowP);
  gl.uniformMatrix4fv(u(shadowP, 'uLight'), false, frame.lightProj);
  gl.bindVertexArray(vao);
  gl.drawArraysInstanced(gl.TRIANGLES, 0, 36, frame.count);
  if (nb > 0) {
    gl.useProgram(ballShadowP);
    gl.uniformMatrix4fv(u(ballShadowP, 'uLight'), false, frame.lightProj);
    gl.uniform3fv(u(ballShadowP, 'uSun'), frame.sun);
    gl.bindVertexArray(ballVao);
    gl.drawArraysInstanced(gl.TRIANGLES, 0, 36, nb);
  }
  if (folk) {
    gl.useProgram(meshShadowP);
    gl.uniformMatrix4fv(u(meshShadowP, 'uLight'), false, frame.lightProj);
    people(gl, meshShadowP, frame, folk);
  }

  const lit = p => {
    gl.useProgram(p);
    gl.uniformMatrix4fv(u(p, 'uViewProj'), false, frame.viewProj);
    gl.uniformMatrix4fv(u(p, 'uLight'), false, frame.lightProj);
    gl.activeTexture(gl.TEXTURE0);
    gl.bindTexture(gl.TEXTURE_2D, shadowTex);
    gl.uniform1i(u(p, 'uShadow'), 0);
    gl.uniform1f(u(p, 'uShadowTexel'), 1 / SHADOW_SIZE);
    gl.uniform3fv(u(p, 'uSun'), frame.sun);
    gl.uniform3fv(u(p, 'uSunColor'), frame.sunColor);
    gl.uniform3fv(u(p, 'uAmbSky'), frame.ambientSky);
    gl.uniform3fv(u(p, 'uAmbGround'), frame.ambientGround);
    gl.uniform3fv(u(p, 'uEye'), frame.eye);
    gl.uniform3fv(u(p, 'uFog'), frame.fog);
    gl.uniform1f(u(p, 'uFogStart'), frame.fogStart);
    gl.uniform1f(u(p, 'uFogScale'), frame.fogScale);
    gl.uniform1f(u(p, 'uTime'), frame.time || 0);
    gl.uniform1f(u(p, 'uNight'), frame.night || 0);
    gl.uniform4fv(u(p, 'uFire'), frame.fire || [0, 0, 0, 0]);
    gl.uniform4fv(u(p, 'uHall'), frame.hall || [0, 0, 0, 0]);
    const spot = frame.spot || [0, 0, 0, 0, 0];
    gl.uniform4fv(u(p, 'uSpot'), spot.slice(0, 4));
    gl.uniform4fv(u(p, 'uBeam'), spot.length >= 9 ? spot.slice(5, 9) : [0, 0, 0, 0]);
    gl.uniform1f(u(p, 'uDark'), spot[4]);
    const hold = frame.hold || [0, 0, 0, 0, 0, 0, 0, 0];
    gl.uniform4fv(u(p, 'uHold0'), hold.slice(0, 4));
    gl.uniform4fv(u(p, 'uHold1'), hold.slice(4, 8));
    // the cars' skins (only the boxes read them)
    gl.activeTexture(gl.TEXTURE4);
    gl.bindTexture(gl.TEXTURE_2D, cars.tex);
    gl.activeTexture(gl.TEXTURE0);
    gl.uniform1i(u(p, 'uCars'), 4);
    gl.uniform4fv(u(p, 'uCarMap'), cars.map);
  };

  // 2. the sky, then the boxes, at the drawing size
  gl.bindFramebuffer(gl.FRAMEBUFFER, sceneFb);
  gl.viewport(0, 0, SW, SH);
  gl.clearColor(0, 0, 0, 0);
  gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
  gl.disable(gl.DEPTH_TEST);
  gl.useProgram(skyP);
  gl.uniform3fv(u(skyP, 'uRight'), frame.right);
  gl.uniform3fv(u(skyP, 'uUp'), frame.up);
  gl.uniform3fv(u(skyP, 'uAhead'), frame.ahead);
  gl.uniform2f(u(skyP, 'uFrame'), SW, SH);
  gl.uniform1f(u(skyP, 'uFocal'), frame.focal * DS);
  gl.uniform1f(u(skyP, 'uScale'), DS);
  gl.uniform3fv(u(skyP, 'uTop'), frame.skyTop);
  gl.uniform3fv(u(skyP, 'uHorizon'), frame.skyHorizon);
  gl.uniform3fv(u(skyP, 'uGlow'), frame.skyGlow);
  gl.uniform3fv(u(skyP, 'uSun'), frame.sun);
  gl.uniform1f(u(skyP, 'uTime'), frame.time || 0);
  gl.uniform1f(u(skyP, 'uNight'), frame.night || 0);
  gl.uniform1f(u(skyP, 'uDark'), frame.hold && frame.hold[3] > 0 ? 0 : (frame.spot || [0, 0, 0, 0, 0])[4]);
  const flyN = frame.flyN || 0;
  gl.uniform1i(u(skyP, 'uFlyN'), flyN);
  if (flyN > 0) gl.uniform4fv(u(skyP, 'uFly'), new Float32Array(frame.fly));
  gl.bindVertexArray(empty);
  gl.drawArrays(gl.TRIANGLES, 0, 3);
  gl.enable(gl.DEPTH_TEST);
  lit(boxP);
  gl.bindVertexArray(vao);
  gl.drawArraysInstanced(gl.TRIANGLES, 0, 36, frame.count);
  if (folk) {
    lit(meshP);
    gl.activeTexture(gl.TEXTURE1);
    gl.bindTexture(gl.TEXTURE_2D, folk.tex);
    gl.uniform1i(u(meshP, 'uPicture'), 1);
    gl.activeTexture(gl.TEXTURE0);
    people(gl, meshP, frame, folk);
  }
  if (nb > 0) {
    lit(ballP);
    gl.uniform1f(u(ballP, 'uClear'), 0);
    gl.bindVertexArray(ballVao);
    gl.drawArraysInstanced(gl.TRIANGLES, 0, 36, nb);
    // then clear plastic, laid over all of it: tested against the depth, not written to it,
    // and leaving what the pixel belongs to as it was
    gl.uniform1f(u(ballP, 'uClear'), 1);
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    gl.depthMask(false);
    gl.colorMask(true, true, true, false);
    gl.drawArraysInstanced(gl.TRIANGLES, 0, 36, nb);
    gl.colorMask(true, true, true, true);
    gl.depthMask(true);
    gl.disable(gl.BLEND);
    gl.uniform1f(u(ballP, 'uClear'), 0);
  }
  await puffs(gl, src, frame, shaderDir + '../');

  // 3. the print: grade, dots and ink, at the drawing size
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
  gl.uniform3fv(u(inkP, 'uGrade'), frame.grade || [1, 1, 0]);
  gl.uniform1f(u(inkP, 'uScale'), DS);
  gl.uniform1f(u(inkP, 'uNight'), frame.night || 0);
  const halo = frame.halo || [0, 0, 0, 0, 0];
  gl.uniform4fv(u(inkP, 'uHalo'), halo.slice(0, 4));
  gl.uniform1f(u(inkP, 'uHaloDepth'), halo[4] || 0);
  gl.uniform3fv(u(inkP, 'uHaloColor'), halo.length >= 8 ? halo.slice(5, 8) : [0, 0, 0]);
  gl.bindVertexArray(empty);
  gl.drawArrays(gl.TRIANGLES, 0, 3);

  // the sheet of buttons and signs, premultiplied, smooth, with its smaller sizes
  const badgesTex = gl.createTexture();
  gl.bindTexture(gl.TEXTURE_2D, badgesTex);
  if (badgesImage) {
    gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, false);
    gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false);
    gl.pixelStorei(gl.UNPACK_COLORSPACE_CONVERSION_WEBGL, gl.NONE);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, gl.RGBA, gl.UNSIGNED_BYTE, badgesImage);
    gl.generateMipmap(gl.TEXTURE_2D);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);
  } else {
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, 1, 1, 0, gl.RGBA, gl.UNSIGNED_BYTE, new Uint8Array(4));
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
  }
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);

  // 4. onto the screen: the print scaled up, the layers and the aim over it
  gl.bindFramebuffer(gl.FRAMEBUFFER, null);
  gl.viewport(0, 0, canvas.width, canvas.height);
  gl.useProgram(blitP);
  gl.activeTexture(gl.TEXTURE0);
  gl.bindTexture(gl.TEXTURE_2D, printTex);
  gl.uniform1i(u(blitP, 'uPrint'), 0);
  gl.activeTexture(gl.TEXTURE1);
  gl.bindTexture(gl.TEXTURE_2D, flatTex);
  gl.uniform1i(u(blitP, 'uFlat'), 1);
  gl.activeTexture(gl.TEXTURE2);
  gl.bindTexture(gl.TEXTURE_2D, hudTex);
  gl.uniform1i(u(blitP, 'uHud'), 2);
  gl.uniform1f(u(blitP, 'uHudRows'), hudImage ? (frame.hudRows || 0) : 0);
  gl.activeTexture(gl.TEXTURE3);
  gl.bindTexture(gl.TEXTURE_2D, badgesTex);
  gl.uniform1i(u(blitP, 'uBadges'), 3);
  const bn = badgesImage ? (frame.badgeN || 0) : 0;
  gl.uniform1i(u(blitP, 'uBadgeN'), bn);
  if (bn > 0) {
    gl.uniform4fv(u(blitP, 'uBadge'), new Float32Array(frame.badge.slice(0, bn * 4)));
    gl.uniform2fv(u(blitP, 'uBadgeOf'), new Float32Array(frame.badgeOf.slice(0, bn * 2)));
  }
  gl.uniform2f(u(blitP, 'uFrameSize'), W, H);
  gl.uniform2f(u(blitP, 'uScreen'), canvas.width, canvas.height);
  gl.uniform1f(u(blitP, 'uScale'), scale);
  gl.uniform1f(u(blitP, 'uTime'), frame.time || 0);
  gl.uniform4fv(u(blitP, 'uTube'), frame.tube || [0, 0, 0, 0]);
  gl.uniform4fv(u(blitP, 'uRing'), frame.ring || [0, 0, 0, 0]);
  gl.uniform3fv(u(blitP, 'uFinger'), frame.finger || [0, 0, 0]);
  const tn = frame.trailN || 0;
  gl.uniform1i(u(blitP, 'uTrailN'), tn);
  if (tn > 0) {
    const t = frame.trail.slice(0, tn * 3);
    gl.uniform3fv(u(blitP, 'uTrail'), new Float32Array(t));
    let x0 = Infinity, y0 = Infinity, x1 = -Infinity, y1 = -Infinity;
    for (let i = 0; i < tn; i++) {
      x0 = Math.min(x0, t[i * 3]); y0 = Math.min(y0, t[i * 3 + 1]);
      x1 = Math.max(x1, t[i * 3]); y1 = Math.max(y1, t[i * 3 + 1]);
    }
    gl.uniform4f(u(blitP, 'uTrailBox'), x0, y0, x1, y1);
  }
  gl.bindVertexArray(empty);
  gl.drawArrays(gl.TRIANGLES, 0, 3);
  gl.finish();
}
