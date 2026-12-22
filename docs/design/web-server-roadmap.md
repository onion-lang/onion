# Roadmap: a web server to put on the internet

Started 2026-12-22. The goal: a program that uses `Server` can face the internet by itself, with
no nginx or Caddy in front. This page lists what is missing, in the order it is being done.

## Done

- [x] Slow or hostile clients cannot stop it (#3924).
- [x] A redeployment cuts no request off: `graceSeconds`, SIGTERM (#3925).
- [x] One can see what it does: `accessLog`, `req.id()`, `metrics`.

## The items

### 1. HTTPS

- [x] Serve TLS 1.2 and 1.3 from a certificate and key in PEM files, as certbot writes them.
- [x] Load a renewed certificate without a restart.
- [x] Redirect plain HTTP to HTTPS, and send `Strict-Transport-Security` when asked to.
- [x] A client that is slow in the handshake holds nothing but its connection.
- [x] Several certificates on one port, chosen by the name asked for (SNI).
- [x] Get and renew certificates by itself (ACME), as Caddy does.

### 2. Limits for each client address

- [x] Connections and requests, with a 429 and `Retry-After`. An IPv6 client counts by its /64.

### 3. Files as a file server sends them

- [x] `ETag`, `Last-Modified` and 304.
- [x] `Range` and 206, for video and for downloads that go on after a break.
- [x] gzip for text, also for what handlers answer.

### 4. Bodies that do not fit in memory

- [x] Read a request's body as a stream, and write an answer as one.
- [x] Forms and file uploads (`multipart/form-data`).

### 5. HTTP/2

- [x] Over TLS, chosen by ALPN; checked with h2spec.

### 6. Evidence

- [x] A thousand connections on one core: virtual threads on Java 24 and later.
- [x] A comparison of speed with a known server, repeatable by a script in the repository.
- [x] A run of several hours under load, watching memory, threads and connections. HTTP/2 and
  virtual threads have had one hour so far.
- [x] Checks against the HTTP/1.1 and WebSocket standards by tools others wrote.
- [ ] A certificate from the real Let's Encrypt. So far only its test server has issued one.

The scripts and results are in [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).

## Left out for now

- HTTP/3. It runs on UDP and needs a QUIC implementation, which the JDK does not offer to programs.
