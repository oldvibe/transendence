# WebSocket and community

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

`WebSocketConfig` and `SessionStompAuthenticationInterceptor` implement a session-based STOMP path; community and chat controllers exist. Baseline backend suite included chat and presence integration tests. This pass did not independently run a two-browser chat, membership, revocation or reconnect journey; consult the prior audit for historical results.
