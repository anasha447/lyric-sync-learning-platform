# Server reachable only through a Cloudflare Tunnel

The VPS opens no web ports. A `cloudflared` container connects out to Cloudflare, and requests for `/api/*` come back through that connection to Traefik. Otherwise anyone who learns the server's address could go around Cloudflare's cache and rate limits, which one small server depends on. Traefik stays for routing and for rate limits per visitor ([ADR-0007](0007-traefik-at-the-edge.md)); Cloudflare now ends the public TLS connection, so Let's Encrypt isn't needed.

## Considered Options

- **Open ports 80 and 443 with a firewall that allows only Cloudflare's addresses:** works, but the list of addresses has to be kept up to date, and the ports stay open.
- **Open ports without a filter:** the original plan. The cache and the limits would be optional for an attacker.

## Consequences

- Without Cloudflare the site is offline. The web app and the DNS already depend on it.
- Every request reaches Traefik from the tunnel's address. Limits must use the visitor's address from Cloudflare's header, and trust that header only from the tunnel. We use the last address in `X-Forwarded-For`, not `CF-Connecting-IP`: Cloudflare writes both, but only there can Traefik count a whole IPv6 network as one visitor.
- Local development and CI don't use the tunnel.
