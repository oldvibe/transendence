# WebSocket and community

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

`WebSocketConfig` and `SessionStompAuthenticationInterceptor` implement a session-based STOMP path; community and chat controllers exist. Baseline backend suite included chat and presence integration tests. This pass did not independently run a two-browser chat, membership, revocation or reconnect journey; consult the prior audit for historical results.

## Third pass, 2026-12-16

SEC-04 and CHAT-01 fixed, see `02` and `03`. Chrome, two users and an admin: live message, password change with automatic reconnection, account disabled while connected. 14 of 14 checks passed.
