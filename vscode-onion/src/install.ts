import * as vscode from 'vscode';
import { findTool } from './tools';

const INSTALLERS = 'https://raw.githubusercontent.com/onion-lang/onion/main';
const NEVER = 'onion.neverOfferInstall';

/** The command of the installation guide. It brings a JDK where there is none. */
function installer(): vscode.ProcessExecution {
    if (process.platform === 'win32') {
        return new vscode.ProcessExecution('powershell.exe',
            ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', `irm ${INSTALLERS}/install.ps1 | iex`]);
    }
    return new vscode.ProcessExecution('sh', ['-c', `curl -fsSL ${INSTALLERS}/install.sh | sh`]);
}

/** Runs the installer in a terminal. True when Onion is there afterwards. */
async function install(): Promise<boolean> {
    const task = new vscode.Task({ type: 'onion', task: 'install' }, vscode.TaskScope.Workspace, 'Install Onion', 'onion', installer());
    task.presentationOptions = { reveal: vscode.TaskRevealKind.Always, focus: false };
    const ended = new Promise<void>(resolve => {
        const listener = vscode.tasks.onDidEndTask(e => {
            if (e.execution.task.name === task.name) {
                listener.dispose();
                resolve();
            }
        });
    });
    await vscode.tasks.executeTask(task);
    await ended;
    return findTool('onion-lsp') !== undefined;
}

export interface Installer {
    /** Asks whether to install Onion, which `reason` needs. */
    offer(reason: string): Promise<void>;
    /** The same when a file is opened, unless the user said never to ask. */
    offerOnce(): Promise<void>;
}

/** `installed` runs once Onion is there. */
export function registerInstaller(context: vscode.ExtensionContext, installed: () => void): Installer {
    const run = async () => {
        if (await install()) {
            installed();
            vscode.window.showInformationMessage('Onion is installed. Press F5 in an .on file to run and debug it.');
        } else {
            vscode.window.showErrorMessage('Onion was not installed. The terminal says why.');
        }
    };
    context.subscriptions.push(vscode.commands.registerCommand('onion.install', run));

    const ask = async (message: string, ...others: string[]) => {
        const answer = await vscode.window.showInformationMessage(message, 'Install Onion', ...others);
        if (answer === 'Install Onion') {
            await run();
        }
        return answer;
    };
    return {
        offer: async reason => { await ask(`${reason} needs Onion, which was not found. If it is installed, set onion.serverPath or ONION_HOME.`); },
        offerOnce: async () => {
            if (context.globalState.get(NEVER) !== true
                && await ask('Onion was not found, so there are only colours. Install it for errors, completion and debugging?', 'Never Ask') === 'Never Ask') {
                await context.globalState.update(NEVER, true);
            }
        },
    };
}
