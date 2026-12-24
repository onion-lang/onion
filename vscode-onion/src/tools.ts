import * as fs from 'fs';
import * as path from 'path';
import * as vscode from 'vscode';

const windows = process.platform === 'win32';

/**
 * The path of `onion` or `onion-lsp`, or undefined: next to the configured server first, then in
 * ONION_HOME, on the PATH, and where the installers put it. An editor started from the desktop
 * often has a shorter PATH than the shell.
 */
export function findTool(name: 'onion' | 'onion-lsp'): string | undefined {
    const file = windows ? `${name}.bat` : name;
    const configured = (vscode.workspace.getConfiguration('onion').get<string>('serverPath') ?? '').trim();
    if (configured !== '' && name === 'onion-lsp') {
        return fs.existsSync(configured) ? configured : undefined;
    }
    const home = process.env['HOME'] || process.env['USERPROFILE'] || '';
    const directories = [
        configured === '' ? '' : path.dirname(configured),
        process.env['ONION_HOME'] ? path.join(process.env['ONION_HOME'], 'bin') : '',
        ...(process.env['PATH'] ?? '').split(path.delimiter),
        ...(windows ? [] : ['/usr/local/bin', '/usr/bin']),
        home === '' ? '' : path.join(home, '.local', 'bin'),
        windows && process.env['LOCALAPPDATA'] ? path.join(process.env['LOCALAPPDATA'], 'Onion', 'bin') : '',
    ];
    return directories.filter(d => d !== '').map(d => path.join(d, file)).find(p => fs.existsSync(p));
}

/** The program and arguments that start `tool`. Node.js cannot start a .bat file by itself. */
export function commandLine(tool: string, args: string[]): { command: string; args: string[] } {
    if (windows && /\.(bat|cmd)$/i.test(tool)) {
        // With `call` in front, cmd.exe keeps the quotes of a path such as C:\Program Files (x86)\...
        return { command: 'cmd.exe', args: ['/d', '/c', 'call', tool, ...args] };
    }
    return { command: tool, args };
}
