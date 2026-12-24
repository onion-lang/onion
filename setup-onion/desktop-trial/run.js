const { runTests, downloadAndUnzipVSCode, resolveCliArgsFromVSCodeExecutablePath } = require('@vscode/test-electron');
const cp = require('child_process'), path = require('path'), fs = require('fs');
(async () => {
  const exe = await downloadAndUnzipVSCode('stable');
  const [cli, ...args] = resolveCliArgsFromVSCodeExecutablePath(exe);
  if (process.platform === 'darwin') args.forEach((a, i) => { if (a.startsWith('--user-data-dir')) args[i] = '--user-data-dir=/tmp/ud'; });   // a socket path has 103 characters at most
  const bin = path.join(process.env.TRIAL, 'bin'); fs.mkdirSync(bin, { recursive: true });
  // the installer finds this as `code`
  const w = process.platform === 'win32';
  fs.writeFileSync(path.join(bin, w ? 'code.cmd' : 'code'), w ? `@"${cli}" ${args.map(a => `"${a}"`).join(' ')} %*\r\n` : `#!/bin/sh\nexec "${cli}" ${args.map(a => `'${a}'`).join(' ')} "$@"\n`, { mode: 0o755 });
  const repo = process.env.REPO, env = { ...process.env, PATH: bin + path.delimiter + process.env.PATH };
  delete env.Path;
  const r = w ? cp.spawnSync('powershell', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', path.join(repo, 'install.ps1'), '-VSCode'], { env, stdio: 'inherit' })
    : cp.spawnSync('sh', [path.join(repo, 'install.sh'), '--vscode'], { env, stdio: 'inherit' });
  if (r.status !== 0) throw new Error('installer ' + r.status);
  fs.mkdirSync(path.join(__dirname, 'empty'), { recursive: true });
  fs.writeFileSync(path.join(__dirname, 'empty', 'package.json'), '{"name":"trial","publisher":"t","version":"0.0.1","engines":{"vscode":"*"}}');
  // no ONION_HOME and no onion on this PATH: the extension must find what the installer put there
  await runTests({ vscodeExecutablePath: exe, extensionDevelopmentPath: path.join(__dirname, 'empty'), extensionTestsPath: path.join(__dirname, 'suite'),
    launchArgs: args.concat('--disable-workspace-trust'), extensionTestsEnv: { TRIAL: process.env.TRIAL, ONION_HOME: undefined } });
  console.log('TRIAL OK');
})().catch(e => { console.error(e); process.exit(1); });
