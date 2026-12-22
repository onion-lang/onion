### Fixed

- **The server turns down more malformed requests with a 400:** a `Host` that is not one host, control characters in headers, and raw non-ASCII bytes in the address.
- **1000 clients that connect at the same moment are no longer dropped.** The queue for new connections grew from 128 to 4096.
