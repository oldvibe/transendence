# DevOps review

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

Compose has db, api, web and Caddy services. The running containers were up. Host PostgreSQL is bound to 127.0.0.1. HTTPS localhost read-only checks succeeded; browser/remote TLS trust was not verified in this pass. The current Compose uses Angular development server, so this is not evidence of production deployment readiness. Home partition `/home/yanait-e` was full; npm cache was redirected to `/tmp` for troubleshooting. No project containers were stopped.

## Third pass, 2026-12-16

OPS-01 (P2), open: the site is served by the Angular development server, services have no health checks, and CI runs `make ps` without requesting the site, so a broken start could pass. Changing this touches the team's demo setup.
