const http = require('http'), fs = require('fs'), crypto = require('crypto'); const zip = fs.readFileSync(process.argv[2]);
const sum = crypto.createHash('sha256').update(zip).digest('hex');
http.createServer((q, r) => r.end(q.url.endsWith('.zip') ? zip : `${sum}  onion-dist-0.171.0.zip\n`)).listen(8123);
