// Smoke test in the game for every Minecraft version (or the ones named): starts the game with Utily Shield and a
// resource pack whose TrueType font replaces Minecraft's default font, so every text on the first screen is opened,
// hinted and rendered in the font sandbox. A second, broken font must be refused without harm. The game saves a
// screenshot and quits by itself (smoketest/src); this script checks the log and prints a summary.
//
//   node smoketest/run.mjs                 every version in versions/
//   node smoketest/run.mjs 1.21 26.3       only these
//   --font <file.ttf>                      the TrueType font to test with (default: Arial from Windows)
//
// Each version plays in versions/<mc>/run/smoketest, a folder of its own (git ignores run/). Results and screenshots
// go to build/smoketest/.

import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { spawn, spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const OUT = path.join(ROOT, 'build', 'smoketest');
const args = process.argv.slice(2);
const fontArg = args.indexOf('--font');
const font = fontArg >= 0 ? args.splice(fontArg, 2)[1] : 'C:/Windows/Fonts/arial.ttf';
const cmp = (a, b) => {
	const x = a.split('.').map(Number), y = b.split('.').map(Number);
	for (let i = 0; i < Math.max(x.length, y.length); i++) if ((x[i] ?? 0) !== (y[i] ?? 0)) return (x[i] ?? 0) - (y[i] ?? 0);
	return 0;
};
const versions = args.length ? args : fs.readdirSync(path.join(ROOT, 'versions')).filter((v) => fs.existsSync(path.join(ROOT, 'versions', v, 'build.gradle'))).sort(cmp);
if (!fs.existsSync(font)) throw new Error(`No font at ${font}; pass one with --font <file.ttf>`);
fs.mkdirSync(OUT, { recursive: true });

const OPTIONS = [
	'onboardAccessibility:false', 'resourcePacks:["vanilla","file/shieldtest"]',
	'soundCategory_master:0.0', 'tutorialStep:none', 'skipMultiplayerWarning:true', 'joinedFirstServer:true', 'narrator:0',
	'pauseOnLostFocus:false', 'guiScale:2', 'fullscreen:false',
].join('\n') + '\n';

function prepare(v) {
	const run = path.join(ROOT, 'versions', v, 'run', 'smoketest');
	for (const d of ['logs', 'screenshots', 'crash-reports']) fs.rmSync(path.join(run, d), { recursive: true, force: true });
	const pack = path.join(run, 'resourcepacks', 'shieldtest');
	fs.rmSync(pack, { recursive: true, force: true });
	const put = (file, data) => {
		fs.mkdirSync(path.dirname(path.join(pack, file)), { recursive: true });
		fs.writeFileSync(path.join(pack, file), data);
	};
	put('pack.mcmeta', JSON.stringify({ pack: {
		description: 'Utily Shield smoke test: a TrueType font as the default font, and a broken one',
		pack_format: 34, supported_formats: [0, 1000], min_format: 0, max_format: 1000,
	} }, null, 2));
	const ttf = fs.readFileSync(font);
	put('assets/minecraft/font/shieldtest.ttf', ttf);
	put('assets/minecraft/font/default.json', JSON.stringify({ providers: [
		{ type: 'ttf', file: 'minecraft:shieldtest.ttf', size: 11, oversample: 2, shift: [0, 0] },
	] }, null, 2));
	// the first 4 KB of the font: FreeType's tables point past the end
	put('assets/shieldtest/font/broken.ttf', ttf.subarray(0, 4096));
	put('assets/shieldtest/font/broken.json', JSON.stringify({ providers: [
		{ type: 'ttf', file: 'shieldtest:broken.ttf', size: 11, oversample: 2, shift: [0, 0] },
	] }, null, 2));
	fs.mkdirSync(run, { recursive: true });
	// keep the game's own options (with their version line, so nothing is upgraded) and set only these
	const file = path.join(run, 'options.txt');
	const lines = fs.existsSync(file) ? fs.readFileSync(file, 'utf8').split(/\r?\n/).filter(Boolean) : [];
	// a new options.txt needs the game's data version, or the game upgrades it from version 0 and drops the pack
	if (!lines.some((l) => l.startsWith('version:'))) {
		const jar = path.join(os.homedir(), '.gradle', 'caches', 'fabric-loom', v, 'minecraft-client.jar');
		const info = fs.existsSync(jar) ? spawnSync(path.join(process.env.SystemRoot || 'C:/Windows', 'System32', 'tar.exe'), ['-xOf', jar, 'version.json'], { encoding: 'utf8' }).stdout : '';
		const dataVersion = info ? JSON.parse(info).world_version : null;
		if (dataVersion) lines.unshift(`version:${dataVersion}`);
	}
	for (const line of OPTIONS.trim().split('\n')) {
		const k = line.slice(0, line.indexOf(':') + 1);
		const i = lines.findIndex((l) => l.startsWith(k));
		if (i >= 0) lines[i] = line; else lines.push(line);
	}
	fs.writeFileSync(file, lines.join('\n') + '\n');
	return run;
}

function gradle(v) {
	return new Promise((resolve) => {
		const log = fs.createWriteStream(path.join(OUT, `${v}.gradle.log`));
		const child = spawn('cmd.exe', ['/c', path.join(ROOT, 'gradlew.bat'), `:mc-${v}:runSmokeTest`, '--console=plain'], { cwd: ROOT, windowsHide: true });
		child.stdout.pipe(log);
		child.stderr.pipe(log);
		const timer = setTimeout(() => {
			spawn('taskkill', ['/pid', String(child.pid), '/t', '/f']);
		}, 20 * 60_000);
		child.on('close', (code) => {
			clearTimeout(timer);
			resolve(code);
		});
	});
}

function check(v, run, code) {
	const logFile = path.join(run, 'logs', 'latest.log');
	const text = fs.existsSync(logFile) ? fs.readFileSync(logFile, 'utf8') : '';
	if (text) fs.copyFileSync(logFile, path.join(OUT, `${v}.latest.log`));
	const shots = fs.existsSync(path.join(run, 'screenshots')) ? fs.readdirSync(path.join(run, 'screenshots')).filter((f) => f.endsWith('.png')) : [];
	if (shots.length) fs.copyFileSync(path.join(run, 'screenshots', shots[0]), path.join(OUT, `${v}.png`));
	const crashes = fs.existsSync(path.join(run, 'crash-reports')) ? fs.readdirSync(path.join(run, 'crash-reports')) : [];
	const checks = {
		'game quit cleanly': code === 0 && /SMOKETEST done/.test(text) && !/SMOKETEST failed/.test(text) && !crashes.length,
		'sandbox started (FreeType 2.15.0, compiled)': /run in FreeType 2\.15\.0 inside a WebAssembly sandbox \(compiled to bytecode\)/.test(text),
		'pack font in the sandbox': /Font minecraft:shieldtest\.ttf runs in the sandbox/.test(text),
		'broken font refused': /shieldtest:broken\.ttf/.test(text) && /could not open shieldtest:broken\.ttf|sandbox could not open/.test(text),
		'no other Shield errors': !text.split('\n').some((l) => /\/ERROR\]|\[ERROR\]/.test(l) && /shield/i.test(l) && !/broken\.ttf/.test(l)),
		screenshot: shots.length > 0,
	};
	const screen = text.match(/SMOKETEST screen (\S+)/)?.[1] ?? '-';
	return { v, ok: Object.values(checks).every(Boolean), checks, screen };
}

const results = [];
for (const v of versions) {
	const run = prepare(v);
	const started = Date.now();
	process.stdout.write(`${v}: running ... `);
	let code = await gradle(v);
	// the computer had no memory to spare for the game (Windows error 1455): wait and try again
	for (let tries = 1; tries < 4 && code !== 0 && /errno=1455|insufficient memory/.test(fs.readFileSync(path.join(OUT, `${v}.gradle.log`), 'utf8')); tries++) {
		process.stdout.write('out of memory, again ... ');
		await new Promise((r) => setTimeout(r, 30_000));
		prepare(v);
		code = await gradle(v);
	}
	const r = check(v, run, code);
	r.seconds = Math.round((Date.now() - started) / 1000);
	results.push(r);
	console.log(`${r.ok ? 'PASS' : 'FAIL'} (${r.seconds} s, screen ${r.screen})${r.ok ? '' : `: ${Object.entries(r.checks).filter(([, ok]) => !ok).map(([n]) => n).join(', ')}`}`);
}
fs.writeFileSync(path.join(OUT, 'results.json'), JSON.stringify(results, null, '\t'));
const failed = results.filter((r) => !r.ok);
console.log(`\n${results.length - failed.length} of ${results.length} passed. Logs and screenshots: ${path.relative(ROOT, OUT)}`);
process.exitCode = failed.length ? 1 : 0;
