// Evaluate JS in the running game WebView (debug build). First: adb forward tcp:9222 localabstract:webview_devtools_remote_$(adb shell pidof com.vikasdeswal.goofyfish)
// usage: node scripts/cdp-eval.mjs "<js expression>"
const expr = process.argv[2];
const list = await (await fetch('http://localhost:9222/json')).json();
const page = list.find(p => p.type === 'page');
const ws = new WebSocket(page.webSocketDebuggerUrl);
await new Promise(r => ws.onopen = r);
ws.send(JSON.stringify({id: 1, method: 'Runtime.evaluate', params: {expression: expr, awaitPromise: true, returnByValue: true, userGesture: true}}));
ws.onmessage = m => { const d = JSON.parse(m.data); if (d.id === 1) { console.log(JSON.stringify(d.result.result?.value ?? d.result, null, 1)); ws.close(); } };
