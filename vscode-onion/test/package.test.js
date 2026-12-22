// Loads the extension out of the built .vsix, with a stand-in for the `vscode` module.
// It catches a package that installs but cannot start: a missing dependency, a missing file,
// or a command that package.json declares and the code never registers.
const assert = require('node:assert');
const { execFileSync } = require('node:child_process');
const fs = require('node:fs');
const Module = require('node:module');
const os = require('node:os');
const path = require('node:path');

const root = path.join(__dirname, '..');
const manifest = JSON.parse(fs.readFileSync(path.join(root, 'package.json'), 'utf8'));
const vsix = path.join(root, `${manifest.name}-${manifest.version}.vsix`);
assert(fs.existsSync(vsix), `${vsix} is missing: run npm run package first`);

const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'onion-vsix-'));
try {
    execFileSync('unzip', ['-q', vsix, '-d', directory]);
    const extension = path.join(directory, 'extension');

    const registered = [];
    // Any class, function or namespace of the API, as far as loading the extension needs one.
    const anything = () => new Proxy(class {}, {
        get: (target, name) => name in target ? target[name] : (name === Symbol.toPrimitive ? () => 0 : anything()),
        apply: () => ({ dispose() {} }),
    });
    const vscode = new Proxy({
        commands: { registerCommand: name => { registered.push(name); return { dispose() {} }; } },
        workspace: { getConfiguration: () => ({ get: () => '/no/such/onion-lsp' }) },
    }, { get: (target, name) => name in target ? target[name] : anything() });

    const load = Module._load;
    Module._load = (name, ...rest) => name === 'vscode' ? vscode : load(name, ...rest);
    require(path.join(extension, manifest.main)).activate({ subscriptions: [] });

    assert.deepStrictEqual(registered.sort(), manifest.contributes.commands.map(c => c.command).sort());
    for (const { path: grammar } of manifest.contributes.grammars) {
        assert(fs.existsSync(path.join(extension, grammar)), `${grammar} is not in the package`);
    }
    console.log(`${path.basename(vsix)} loads and registers ${registered.length} commands`);
} finally {
    fs.rmSync(directory, { recursive: true, force: true });
}
