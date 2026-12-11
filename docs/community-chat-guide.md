# Community and global chat

The authenticated `/community` page lets users create and join channels, leave them, start discussions and reply. Discussions and replies require channel membership. The page also includes one global chat shared by all signed-in users; it is not a private or per-channel chat.

Community requests use `/api/v1/community/channels` and `/api/v1/community/discussions`. Global chat history is read from `GET /api/v1/chat/global/messages`. The browser connects to `/ws` with its session cookie; authentication comes from the HTTP WebSocket handshake, not an access token in the STOMP CONNECT frame. It then subscribes to `/topic/global-chat` and publishes messages to `/app/chat/global`. The server derives the sender from the authenticated principal and persists valid messages. Clients cannot SEND directly to broker topics or subscribe to arbitrary destinations.

On reconnect, the client resubscribes and loads the most recent history page; older pages can be requested in the chat panel. Authentication is checked when a WebSocket session connects. Expiration or revocation of an already-connected session is not currently enforced until reconnect, and should be addressed before treating the chat as production-ready. The frontend shows connection and history errors, but STOMP sends do not yet provide an individual delivery receipt.

For local development, configure `APP_CORS_ORIGIN` to match the browser's frontend origin, including its port, and ensure the Angular proxy forwards `/ws` with WebSocket support. Rebuild the backend when its code changes. Community and chat are protected; register and sign in first.
