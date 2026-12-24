const vscode = require('vscode'); const path = require('path'); const fs = require('fs');
const wait = ms => new Promise(r => setTimeout(r, ms));
exports.run = async () => {
  const file = path.join(process.env.TRIAL, 'my work', 'hello.on');
  const events = [];
  vscode.debug.registerDebugAdapterTrackerFactory('onion', { createDebugAdapterTracker: () => ({
    onDidSendMessage: m => { events.push(m); }, onError: e => console.log('adapter error', e), onExit: c => console.log('adapter exit', c) }) });
  const doc = await vscode.workspace.openTextDocument(file); await vscode.window.showTextDocument(doc);
  const ext = vscode.extensions.getExtension('onion-lang.onion-lang'); await ext.activate(); console.log('active', ext.packageJSON.version);
  let symbols; for (let i = 0; i < 30 && !(symbols && symbols.length); i++) { await wait(1000); symbols = await vscode.commands.executeCommand('vscode.executeDocumentSymbolProvider', doc.uri); }
  console.log('symbols', (symbols || []).map(s => s.name).join(','));
  vscode.debug.addBreakpoints([new vscode.SourceBreakpoint(new vscode.Location(doc.uri, new vscode.Position(3, 0)))]);
  await vscode.commands.executeCommand('onion.debugScript');
  let stopped; for (let i = 0; i < 40 && !stopped; i++) { await wait(1000); stopped = events.find(e => e.event === 'stopped'); }
  if (!stopped) { console.log(JSON.stringify(events).slice(0, 3000)); throw new Error('no breakpoint hit'); }
  const s = vscode.debug.activeDebugSession;
  const st = await s.customRequest('stackTrace', { threadId: stopped.body.threadId });
  const v = await s.customRequest('evaluate', { expression: 'sum + x', frameId: st.stackFrames[0].id });
  console.log('STOPPED at line', st.stackFrames[0].line, 'sum + x =', v.result);
  await vscode.debug.stopDebugging(s);
};
