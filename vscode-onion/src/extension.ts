import * as vscode from 'vscode';
import {
    LanguageClient,
    LanguageClientOptions,
    ServerOptions,
    TransportKind
} from 'vscode-languageclient/node';
import { registerDebugging } from './debug';
import { registerInstaller } from './install';
import { commandLine, findTool } from './tools';

let client: LanguageClient | undefined;
let runOutputChannel: vscode.OutputChannel | undefined;

export function activate(context: vscode.ExtensionContext) {
    console.log('Onion Language extension is now active');

    const installer = registerInstaller(context, () => {
        if (!client) {
            startLanguageClient();
        }
    });

    // Highlighting comes from the TextMate grammar and needs no program. The rest needs Onion.
    if (!startLanguageClient()) {
        void installer.offerOnce();
    }

    const restartCommand = vscode.commands.registerCommand('onion.restartServer', async () => {
        if (client) {
            await client.stop();
            client = undefined;
        }
        const started = startLanguageClient();
        if (started) {
            vscode.window.showInformationMessage('Onion Language Server restarted');
        } else {
            await installer.offer('The language server');
        }
    });

    const runScriptCommand = vscode.commands.registerCommand('onion.runScript', async () => {
        const editor = vscode.window.activeTextEditor;
        if (!editor) {
            vscode.window.showWarningMessage('No active Onion script to run.');
            return;
        }
        const document = editor.document;
        if (document.languageId !== 'onion') {
            vscode.window.showWarningMessage('The active file is not an Onion script.');
            return;
        }
        if (document.isUntitled) {
            vscode.window.showWarningMessage('Save the Onion script before running it.');
            return;
        }

        const scriptPath = document.fileName;
        const onionPath = findTool('onion');
        if (!onionPath) {
            await installer.offer('Running a script');
            return;
        }

        if (!runOutputChannel) {
            runOutputChannel = vscode.window.createOutputChannel('Onion Script');
        }
        runOutputChannel.show(true);
        runOutputChannel.appendLine(`Running: ${scriptPath}`);
        runOutputChannel.appendLine('');

        const task = new vscode.Task(
            { type: 'onion', task: 'run' },
            vscode.TaskScope.Workspace,
            'Run Onion Script',
            'onion',
            new vscode.ShellExecution(
                { value: onionPath, quoting: vscode.ShellQuoting.Strong },
                [{ value: scriptPath, quoting: vscode.ShellQuoting.Strong }]
            )
        );
        task.presentationOptions = {
            reveal: vscode.TaskRevealKind.Always,
            panel: vscode.TaskPanelKind.Shared,
            clear: true
        };

        try {
            const execution = await vscode.tasks.executeTask(task);
            const disposable = vscode.tasks.onDidEndTaskProcess(e => {
                if (e.execution === execution) {
                    disposable.dispose();
                    if (e.exitCode !== 0) {
                        runOutputChannel?.appendLine(`\nProcess exited with code ${e.exitCode}`);
                    } else {
                        runOutputChannel?.appendLine('\nDone.');
                    }
                }
            });
            context.subscriptions.push(disposable);
        } catch (e) {
            vscode.window.showErrorMessage(`Failed to run Onion script: ${e}`);
        }
    });

    context.subscriptions.push(restartCommand, runScriptCommand);
    registerDebugging(context, installer);
}

/** Start the language client if a server executable exists. Returns true if started. */
function startLanguageClient(): boolean {
    const serverPath = findTool('onion-lsp');
    if (!serverPath) {
        console.log('Onion: no onion-lsp executable found; running in syntax-highlighting-only mode.');
        return false;
    }

    const serverOptions: ServerOptions = {
        run: { ...commandLine(serverPath, []), transport: TransportKind.stdio },
        debug: { ...commandLine(serverPath, []), transport: TransportKind.stdio }
    };

    const clientOptions: LanguageClientOptions = {
        documentSelector: [{ scheme: 'file', language: 'onion' }],
        synchronize: {
            fileEvents: vscode.workspace.createFileSystemWatcher('**/*.on')
        },
        outputChannelName: 'Onion Language Server'
    };

    client = new LanguageClient(
        'onionLanguageServer',
        'Onion Language Server',
        serverOptions,
        clientOptions
    );
    client.start();
    return true;
}

export function deactivate(): Thenable<void> | undefined {
    if (!client) {
        return undefined;
    }
    return client.stop();
}
