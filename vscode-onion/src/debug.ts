import * as fs from 'fs';
import * as path from 'path';
import * as vscode from 'vscode';
import { Installer } from './install';
import { commandLine, findTool } from './tools';

/** The directory at or above `directory` that has an onion.toml. */
function projectOf(directory: string): string | undefined {
    for (let at = directory; ; at = path.dirname(at)) {
        if (fs.existsSync(path.join(at, 'onion.toml'))) {
            return at;
        }
        if (at === path.dirname(at)) {
            return undefined;
        }
    }
}

/** How to debug a file: a project's sources run as `onion run` or `onion test`, any other file as a script. */
export function configurationFor(file: string): vscode.DebugConfiguration {
    const base = { type: 'onion', request: 'launch' };
    const project = projectOf(path.dirname(file));
    const place = project === undefined ? '' : path.relative(project, file).split(path.sep)[0];
    if (place === 'src') {
        return { ...base, name: 'Onion: Project', command: 'run', cwd: project };
    }
    if (place === 'tests') {
        return { ...base, name: 'Onion: Tests', command: 'test', cwd: project };
    }
    return { ...base, name: 'Onion: Script', program: file };
}

class OnionDebugConfigurations implements vscode.DebugConfigurationProvider {
    /** What a new launch.json contains. */
    provideDebugConfigurations(folder: vscode.WorkspaceFolder | undefined): vscode.DebugConfiguration[] {
        const script = { type: 'onion', request: 'launch', name: 'Onion: Script', program: '${file}' };
        if (folder === undefined || !fs.existsSync(path.join(folder.uri.fsPath, 'onion.toml'))) {
            return [script];
        }
        const cwd = '${workspaceFolder}';
        return [
            { type: 'onion', request: 'launch', name: 'Onion: Project', command: 'run', cwd },
            { type: 'onion', request: 'launch', name: 'Onion: Tests', command: 'test', cwd },
            script,
        ];
    }

    resolveDebugConfiguration(folder: vscode.WorkspaceFolder | undefined, configuration: vscode.DebugConfiguration): vscode.DebugConfiguration | undefined {
        // F5 without a launch.json gives an empty configuration.
        if (!configuration.type && !configuration.request && !configuration.name) {
            const document = vscode.window.activeTextEditor?.document;
            if (document?.languageId !== 'onion' || document.isUntitled) {
                vscode.window.showWarningMessage('Open and save an Onion file to debug it.');
                return undefined;
            }
            return this.showOutput(configurationFor(document.fileName));
        }
        if (!configuration.program && !configuration.cwd && folder !== undefined) {
            configuration.cwd = folder.uri.fsPath;
        }
        return this.showOutput(configuration);
    }

    /** The program writes to a terminal, which the debug console would otherwise cover. */
    private showOutput(configuration: vscode.DebugConfiguration): vscode.DebugConfiguration {
        if (configuration.request === 'launch' && configuration.console !== 'internalConsole') {
            configuration.internalConsoleOptions ??= 'neverOpen';
        }
        return configuration;
    }
}

class OnionDebugAdapters implements vscode.DebugAdapterDescriptorFactory {
    constructor(private readonly installer: Installer) { }

    createDebugAdapterDescriptor(): vscode.DebugAdapterDescriptor {
        const server = findTool('onion-lsp');
        if (server === undefined) {
            void this.installer.offer('Debugging');
            throw new Error('Debugging needs onion-lsp, which was not found. Install Onion, or set onion.serverPath or ONION_HOME.');
        }
        const { command, args } = commandLine(server, ['--debug-adapter']);
        return new vscode.DebugAdapterExecutable(command, args);
    }
}

async function debugScript(): Promise<void> {
    const document = vscode.window.activeTextEditor?.document;
    if (document === undefined || document.languageId !== 'onion' || document.isUntitled) {
        vscode.window.showWarningMessage('Open and save an Onion file to debug it.');
        return;
    }
    await vscode.debug.startDebugging(vscode.workspace.getWorkspaceFolder(document.uri), configurationFor(document.fileName));
}

export function registerDebugging(context: vscode.ExtensionContext, installer: Installer): void {
    context.subscriptions.push(
        vscode.debug.registerDebugConfigurationProvider('onion', new OnionDebugConfigurations()),
        vscode.debug.registerDebugAdapterDescriptorFactory('onion', new OnionDebugAdapters(installer)),
        vscode.commands.registerCommand('onion.debugScript', debugScript)
    );
}
