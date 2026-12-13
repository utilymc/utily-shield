// Publishes a Utily Shield release on Modrinth (project utily-shield): one Modrinth version per Minecraft version,
// from the jars in build/release and the notes in release-notes/<version>/en_us/desc.md.
//
//   node tools/modrinth.mjs login              ask for the Modrinth token (hidden) and keep it
//   node tools/modrinth.mjs status             the project and its versions
//   node tools/modrinth.mjs release 0.1.0      create the project as a draft if it is missing, upload what is missing
//   node tools/modrinth.mjs texts 0.1.0        put modrinth/description.md on the project page and modrinth/release-0.1.0.md
//                                              as the changelog of every Modrinth version of 0.1.0
//   node tools/modrinth.mjs forget             delete the kept token
//
// The token (modrinth.com, Settings, Personal access tokens; scopes: Create projects, Read projects, Write projects,
// Create versions, Read versions) is asked for once in the terminal without being shown, then kept encrypted for
// your Windows account (DPAPI) in %USERPROFILE%\.utily-shield\modrinth-token.dpapi. It is never printed and only sent
// to api.modrinth.com. No dependencies besides Node 20+.

import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const API = 'https://api.modrinth.com/v2';
const SLUG = 'utily-shield';
const UA = 'utilymc/utily-shield (https://utilymc.net/shield/)';
const TOKEN_FILE = path.join(os.homedir(), '.utily-shield', 'modrinth-token.dpapi');

// ------------------------------------------------------------------------------------------------ the token

function powershell(script, input) {
	const res = spawnSync('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command', script], { input, encoding: 'utf8', windowsHide: true });
	if (res.status !== 0) throw new Error('Windows could not encrypt or decrypt the kept token. Run "node tools/modrinth.mjs forget", then login.');
	return res.stdout.trim();
}
const loadToken = () => (fs.existsSync(TOKEN_FILE)
	? powershell('$b = [Console]::In.ReadToEnd().Trim(); $s = ConvertTo-SecureString $b; [Runtime.InteropServices.Marshal]::PtrToStringBSTR([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))', fs.readFileSync(TOKEN_FILE, 'utf8')) || null
	: null);
function saveToken(token) {
	const blob = powershell('$t = [Console]::In.ReadToEnd().Trim(); ConvertTo-SecureString $t -AsPlainText -Force | ConvertFrom-SecureString', token);
	fs.mkdirSync(path.dirname(TOKEN_FILE), { recursive: true });
	fs.writeFileSync(TOKEN_FILE, blob);
}

function askSecret(question) {
	if (!process.stdin.isTTY) throw new Error('This needs an interactive terminal, so the token is never part of a log.');
	return new Promise((resolve, reject) => {
		process.stderr.write(question);
		let text = '';
		process.stdin.setRawMode(true);
		process.stdin.resume();
		process.stdin.setEncoding('utf8');
		const done = (fn) => {
			process.stdin.setRawMode(false);
			process.stdin.pause();
			process.stdin.removeListener('data', onData);
			process.stderr.write('\n');
			fn();
		};
		const onData = (chunk) => {
			for (const ch of chunk) {
				if (ch === '\r' || ch === '\n') return done(() => resolve(text.replace(/\x1b\[20[01]~/g, '').trim()));
				if (ch === '\u0003') return done(() => reject(new Error('Cancelled.')));
				if (ch === '\u007f' || ch === '\b') text = text.slice(0, -1);
				else text += ch;
			}
		};
		process.stdin.on('data', onData);
	});
}

// ------------------------------------------------------------------------------------------------ the API

let token;
async function call(method, route, body) {
	const headers = { Authorization: token, 'User-Agent': UA };
	if (body && !(body instanceof FormData)) {
		headers['Content-Type'] = 'application/json';
		body = JSON.stringify(body);
	}
	for (;;) {
		const res = await fetch(API + route, { method, headers, body });
		if (res.status === 429) {
			await new Promise((r) => setTimeout(r, (Number(res.headers.get('x-ratelimit-reset')) || 5) * 1000));
			continue;
		}
		const text = await res.text();
		if (res.status === 404 && method === 'GET') return null;
		if (!res.ok) throw new Error(`${method} ${route}: ${res.status} ${text.slice(0, 400)}`);
		return text ? JSON.parse(text) : null;
	}
}

async function signIn(ask) {
	token = loadToken();
	const kept = !!token;
	if (!token) {
		if (!ask) throw new Error('No kept token. Run "node tools/modrinth.mjs login" in a terminal first.');
		token = await askSecret('Modrinth token (not shown while you type or paste, Enter when done): ');
	}
	// a personal access token looks like mrp_ and letters and digits; anything else was pasted by mistake and is not
	// kept (Modrinth answers public requests even with a wrong token, so this is the only check before an upload)
	if (!/^mrp_[A-Za-z0-9]{20,}$/.test(token)) {
		const what = `${token.length} characters, ${token.startsWith('mrp_') ? 'starts with mrp_' : 'does not start with mrp_'}${/\s/.test(token) ? ', contains spaces' : ''}`;
		if (kept) fs.rmSync(TOKEN_FILE, { force: true });
		throw new Error(`That is not a Modrinth token (${what}); nothing was kept. Copy it again from Settings, Personal access tokens, and run login again.`);
	}
	// checked with the project (Read projects), not with /user, which needs the extra scope Read user data
	const check = await fetch(`${API}/project/${SLUG}`, { headers: { Authorization: token, 'User-Agent': UA } });
	if (check.status === 401) {
		if (kept) fs.rmSync(TOKEN_FILE, { force: true });
		throw new Error(`Modrinth did not accept the token (401). What arrived: ${token.length} characters, ${token.startsWith('mrp_') ? 'starts with mrp_' : 'does not start with mrp_'}${/\s/.test(token) ? ', contains spaces' : ''}. Copy it again from Settings, Personal access tokens, and run login again.`);
	}
	if (!kept) {
		saveToken(token);
		console.log(`Token kept, encrypted for your Windows account, in ${TOKEN_FILE}`);
	}
	console.log(`Modrinth accepted the token (project ${SLUG}: ${check.status === 404 ? 'not there yet' : 'found'}).`);
}

// ------------------------------------------------------------------------------------------------ the project

const SUMMARY = 'Secures your game against attacks from outside, such as malicious resource packs: fonts run in a sandbox, so Minecraft2Shell cannot get out.';

async function createProject() {
	const form = new FormData();
	form.append('data', JSON.stringify({
		slug: SLUG,
		title: 'Utily Shield',
		description: SUMMARY,
		categories: ['utility'],
		client_side: 'required',
		server_side: 'unsupported',
		body: fs.readFileSync(path.join(ROOT, 'modrinth', 'description.md'), 'utf8'),
		project_type: 'mod',
		license_id: 'GPL-3.0-only',
		source_url: 'https://github.com/utilymc/utily-shield',
		issues_url: 'https://github.com/utilymc/utily-shield/issues',
		discord_url: 'https://discord.gg/wwQMVzz7cc',
		is_draft: true,
		initial_versions: [],
	}));
	const icon = fs.readFileSync(path.join(ROOT, 'src', 'main', 'resources', 'assets', 'utily-shield', 'icon.png'));
	form.append('icon', new Blob([icon], { type: 'image/png' }), 'icon.png');
	return call('POST', '/project', form);
}

async function release(version) {
	await signIn(false);
	let project = await call('GET', `/project/${SLUG}`);
	if (!project) {
		console.log(`No project ${SLUG} on Modrinth yet: creating it as a draft.`);
		project = await createProject();
	}
	console.log(`Project ${project.title} (${project.slug}), status ${project.status}.`);
	const notesFile = path.join(ROOT, 'release-notes', version, 'en_us', 'desc.md');
	const changelog = releaseText(version);
	const channel = /alpha/i.test(fs.readFileSync(notesFile, 'utf8').split('\n')[0]) ? 'alpha' : /beta/i.test(fs.readFileSync(notesFile, 'utf8').split('\n')[0]) ? 'beta' : 'release';
	const jars = fs.readdirSync(path.join(ROOT, 'build', 'release')).filter((f) => f.endsWith(`-${version}.jar`));
	if (!jars.length) throw new Error(`No jars for ${version} in build/release: run gradlew buildAll -Prelease`);
	const have = await call('GET', `/project/${project.id}/version`) || [];
	for (const jar of jars) {
		const mc = jar.match(/-fabric-(.+)-[^-]+\.jar$/)[1];
		const number = `${version}+${mc}`;
		if (have.some((v) => v.version_number === number)) {
			console.log(`  ${number}: already there`);
			continue;
		}
		const form = new FormData();
		form.append('data', JSON.stringify({
			project_id: project.id,
			name: `Utily Shield ${version}${channel === 'release' ? '' : ` ${channel[0].toUpperCase()}${channel.slice(1)}`} for Minecraft ${mc}`,
			version_number: number,
			changelog,
			dependencies: [],
			game_versions: [mc],
			version_type: channel,
			loaders: ['fabric'],
			featured: false,
			status: 'listed',
			file_parts: ['jar'],
			primary_file: 'jar',
		}));
		form.append('jar', new Blob([fs.readFileSync(path.join(ROOT, 'build', 'release', jar))], { type: 'application/java-archive' }), jar);
		await call('POST', '/version', form);
		console.log(`  ${number}: uploaded`);
	}
	if (project.status === 'draft') console.log(`\nThe project is a draft: open https://modrinth.com/mod/${SLUG}/settings, add a gallery if you like, and submit it for review. Modrinth makes it public after the review.`);
}

// the changelog of a version on Modrinth: modrinth/release-<version>.md (with its banner and dividers), else the plain
// release notes
function releaseText(version) {
	const own = path.join(ROOT, 'modrinth', `release-${version}.md`);
	if (fs.existsSync(own)) return fs.readFileSync(own, 'utf8');
	return fs.readFileSync(path.join(ROOT, 'release-notes', version, 'en_us', 'desc.md'), 'utf8').replace(/^# .*\n+/, '');
}

async function texts(version) {
	await signIn(false);
	const project = await call('GET', `/project/${SLUG}`);
	if (!project) throw new Error(`No project ${SLUG} on Modrinth.`);
	await call('PATCH', `/project/${project.id}`, { body: fs.readFileSync(path.join(ROOT, 'modrinth', 'description.md'), 'utf8') });
	console.log(`${project.title}: description updated from modrinth/description.md`);
	const changelog = releaseText(version);
	const versions = (await call('GET', `/project/${project.id}/version`) || []).filter((v) => v.version_number.split('+')[0] === version);
	for (const v of versions) {
		await call('PATCH', `/version/${v.id}`, { changelog });
		console.log(`  ${v.version_number}: changelog updated`);
	}
	if (!versions.length) console.log(`  no Modrinth version of ${version} yet`);
}

async function status() {
	await signIn(false);
	const project = await call('GET', `/project/${SLUG}`);
	if (!project) return console.log(`No project ${SLUG} on Modrinth (or the token may not see it).`);
	console.log(`${project.title} (${project.slug}): ${project.status}, ${project.downloads} downloads`);
	for (const v of await call('GET', `/project/${project.id}/version`) || []) console.log(`  ${v.version_number}  ${v.version_type}  ${v.game_versions.join(', ')}  ${v.status}`);
}

const [command, arg] = process.argv.slice(2);
try {
	if (command === 'login') await signIn(true);
	else if (command === 'forget') { fs.rmSync(TOKEN_FILE, { force: true }); console.log('The kept token is deleted.'); }
	else if (command === 'status') await status();
	else if (command === 'texts' && arg) await texts(arg);
	else if (command === 'release' && arg) await release(arg);
	else console.log('usage: node tools/modrinth.mjs login | status | release <version> | texts <version> | forget');
} catch (err) {
	console.error(`\n${err.message}`);
	process.exitCode = 1;
}
