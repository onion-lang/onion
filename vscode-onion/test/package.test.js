// Loads the extension out of the built .vsix, with a stand-in for the `vscode` module.
// It also asks it for debug configurations and for the debugger's command.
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

    // The stores show these.
    for (const file of [manifest.icon, 'readme.md', 'LICENSE.txt']) assert(fs.existsSync(path.join(extension, file)), file);

    const home = path.join(directory, 'onion home');
    fs.mkdirSync(path.join(home, 'bin'), { recursive: true });
    const server = path.join(home, 'bin', process.platform === 'win32' ? 'onion-lsp.bat' : 'onion-lsp');
    process.env.ONION_HOME = home;

    const registered = [];
    const debug = {};
    let serverPath = '/no/such/onion-lsp';
    const offers = [];
    // Any class, function or namespace of the API, as far as loading the extension needs one.
    const anything = () => new Proxy(class {}, {
        get: (target, name) => name in target ? target[name] : (name === Symbol.toPrimitive ? () => 0 : anything()),
        apply: () => ({ dispose() {} }),
    });
    const vscode = new Proxy({
        commands: { registerCommand: name => { registered.push(name); return { dispose() {} }; } },
        workspace: { getConfiguration: () => ({ get: () => serverPath }) },
        window: {
            activeTextEditor: undefined,
            showWarningMessage() {},
            showInformationMessage: async (message, ...answers) => { offers.push({ message, answers }); return answers.find(a => a !== 'Install Onion'); },
        },
        debug: {
            registerDebugConfigurationProvider: (_type, provider) => { debug.provider = provider; return { dispose() {} }; },
            registerDebugAdapterDescriptorFactory: (_type, factory) => { debug.factory = factory; return { dispose() {} }; },
        },
        DebugAdapterExecutable: class { constructor(command, args) { Object.assign(this, { command, args }); } },
    }, { get: (target, name) => name in target ? target[name] : anything() });

    const load = Module._load;
    Module._load = (name, ...rest) => name === 'vscode' ? vscode : load(name, ...rest);
    const state = new Map();
    const globalState = { get: key => state.get(key), update: async (key, value) => { state.set(key, value); } };
    require(path.join(extension, manifest.main)).activate({ subscriptions: [], globalState });

    assert.deepStrictEqual(registered.sort(), manifest.contributes.commands.map(c => c.command).sort());

    // Without Onion it offers to install it, until the user says never.
    assert.deepStrictEqual(offers.map(o => o.answers), [['Install Onion', 'Never Ask']]);
    setImmediate(() => assert.deepStrictEqual([...state.values()], [true]));

    // The debugger is `onion-lsp --debug-adapter`, wherever Onion is installed.
    assert.throws(() => debug.factory.createDebugAdapterDescriptor(), /onion-lsp/);
    assert.match(offers.at(-1).message, /Debugging needs Onion/);
    serverPath = '';
    fs.writeFileSync(server, '');
    const adapter = debug.factory.createDebugAdapterDescriptor();
    assert.deepStrictEqual([adapter.command, ...adapter.args].slice(-2), [server, '--debug-adapter']);

    // F5 without a launch.json: a project's sources run as the project, other files as scripts.
    const project = path.join(directory, 'project');
    fs.mkdirSync(project);
    fs.writeFileSync(path.join(project, 'onion.toml'), '');
    const configured = (...file) => {
        const fileName = path.join(...file);
        vscode.window.activeTextEditor = { document: { fileName, languageId: 'onion', isUntitled: false } };
        const { command, program, cwd } = debug.provider.resolveDebugConfiguration(undefined, {});
        return { command, program, cwd };
    };
    assert.deepStrictEqual(configured(project, 'src', 'a', 'main.on'), { command: 'run', program: undefined, cwd: project });
    assert.deepStrictEqual(configured(project, 'tests', 'main_test.on'), { command: 'test', program: undefined, cwd: project });
    const script = path.join(directory, 'hello.on');
    assert.deepStrictEqual(configured(script), { command: undefined, program: script, cwd: undefined });
    vscode.window.activeTextEditor = undefined;
    assert.strictEqual(debug.provider.resolveDebugConfiguration(undefined, {}), undefined);

    for (const { path: grammar } of manifest.contributes.grammars) {
        assert(fs.existsSync(path.join(extension, grammar)), `${grammar} is not in the package`);
    }
    console.log(`${path.basename(vsix)} loads and registers ${registered.length} commands`);
} finally {
    fs.rmSync(directory, { recursive: true, force: true });
}
