# Friends, Global Chat & Presence — Frontend Integration Guide

This document describes how the Angular frontend talks to the Spring Boot backend for the
**friend system**, the **global chat**, and **online/offline presence**.

Everything below is taken from the current backend code:

| Area | Backend source |
| --- | --- |
| Friend REST API | `modules/friend/controller/FriendController.java`, `dto/FriendDtos.java`, `service/FriendService.java` |
| Chat REST history | `modules/chat/controller/ChatController.java`, `service/ChatService.java` |
| Chat WebSocket | `modules/chat/controller/ChatWebSocketController.java` |
| Presence | `modules/chat/presence/OnlineUserService.java`, `PresenceEventListener.java`, `PresenceEvent.java` |
| WebSocket config | `config/WebSocketConfig.java` |
| STOMP authentication | `modules/auth/security/JwtStompAuthenticationInterceptor.java` |
| Security rules | `config/SecurityConfig.java` |
| Errors | `shared/exception/GlobalExceptionHandler.java`, `ApiError.java`, `ErrorCode.java` |
| Pagination | `shared/dto/PageResponse.java`, `shared/pagination/WebPageables.java` |

---

## 1. Common conventions

### Base URL and dev proxy

The Angular app already proxies requests (`frontend/proxy.conf.json`):

- `/api` → `http://localhost:8080`
- `/ws` → `ws://localhost:8080` (with `ws: true`)

So with `environment.apiUrl = '/api'`, the paths in this document can be used as-is.
In production, use the same origin and `wss://<host>/ws` for WebSocket.

> Note the two different REST prefixes:
>
> - Friends: `/api/friends`
> - Chat history: `/api/v1/chat`

### Authentication (REST)

Every friend and chat REST endpoint requires a **valid access token**:

```
Authorization: Bearer <accessToken>
```

The existing `auth.interceptor.ts` already adds this header for `/api` requests.
Missing, expired, or invalid tokens produce `401`:

```json
{
  "timestamp": "2026-12-08T14:31:07.921Z",
  "status": 401,
  "code": "UNAUTHORIZED",
  "message": "Authentication required",
  "path": "/api/friends"
}
```

An invalid or expired token uses `"code": "INVALID_TOKEN"` and
`"message": "Invalid or expired access token"` instead.

### Error shape

All REST errors use the same body:

```json
{
  "timestamp": "2026-12-08T14:31:07.921Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "userId: must not be the current user",
  "path": "/api/friends/requests/2f1c0a9e-7c3b-4b6e-9f0a-1d2e3f4a5b6c"
}
```

`fieldErrors` is present **only** for validation errors that have per-field details:

```json
{
  "timestamp": "2026-12-08T14:31:07.921Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Invalid request",
  "path": "/api/friends/requests/not-a-uuid",
  "fieldErrors": {
    "userId": "invalid value"
  }
}
```

Status codes used by this API:

| `code` | HTTP status | Meaning |
| --- | --- | --- |
| `VALIDATION_ERROR` | 400 | Bad input / domain rule violation |
| `UNAUTHORIZED` | 401 | No token |
| `INVALID_TOKEN` | 401 | Expired/invalid token |
| `FORBIDDEN` | 403 | Access denied |
| `NOT_FOUND` | 404 | Unknown user, request, or friendship |
| `CONFLICT` | 409 | Duplicate request / already friends |
| `INTERNAL_ERROR` | 500 | Unexpected server error |

Timestamps are ISO-8601 in UTC (for example `2026-12-08T14:32:05.123456Z`).
`fieldErrors` is omitted from the JSON when empty.

### Enums

```ts
type FriendStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';
type PresenceStatus = 'ONLINE' | 'OFFLINE';
```

---

## 2. Friend system (REST)

### Concepts

- A friend request is a **directed row**: `requester` sent it, `addressee` received it.
- A request starts as `PENDING`. The addressee can `ACCEPT` or `REJECT` it.
- Only an `ACCEPTED` row is a friendship; it works in both directions.
- A user cannot send a request to themselves, and a pair of users has at most one row.
- A rejected request can be sent again; doing so reuses the existing row and resets it to
  `PENDING` in the direction of the new sender.
- The acting user is always taken from the JWT. No user id is ever sent in a body.

### Endpoint summary

| Method | Path | Purpose | Success |
| --- | --- | --- | --- |
| `POST` | `/api/friends/requests/{userId}` | Send a friend request to `userId` | `201` |
| `GET` | `/api/friends/requests/received` | List requests received by me | `200` |
| `GET` | `/api/friends/requests/sent` | List requests sent by me | `200` |
| `POST` | `/api/friends/requests/{requestId}/accept` | Accept a request addressed to me | `200` |
| `POST` | `/api/friends/requests/{requestId}/reject` | Reject a request addressed to me | `200` |
| `GET` | `/api/friends` | List my accepted friends | `200` |
| `DELETE` | `/api/friends/{userId}` | Remove a friend | `204` |

There are **no request bodies** on any friend endpoint. Parameters are path variables or
query parameters only.

### 2.1 Send a friend request

```
POST /api/friends/requests/{userId}
```

`userId` = UUID of the user to add.

**Success — `201 Created`** (`FriendRequestResponse`):

```json
{
  "id": "7b2f9d41-3c58-4f0a-9e21-6a8b7c9d0e1f",
  "requester": {
    "id": "6d5e4f3a-2b1c-4d0e-8f9a-0b1c2d3e4f5a",
    "displayName": "Alice",
    "image": "https://cdn.example.com/avatars/alice.png",
    "anonymous": false
  },
  "addressee": {
    "id": "2f1c0a9e-7c3b-4b6e-9f0a-1d2e3f4a5b6c",
    "displayName": "Bob",
    "image": null,
    "anonymous": false
  },
  "status": "PENDING",
  "createdAt": "2026-12-08T14:32:05.123456Z",
  "updatedAt": "2026-12-08T14:32:05.123456Z"
}
```

`image` may be `null`. `anonymous` comes from the user's profile.

**Errors**

| Status | `code` | When | `message` example |
| --- | --- | --- | --- |
| 400 | `VALIDATION_ERROR` | `userId` is my own id | `userId: must not be the current user` |
| 400 | `VALIDATION_ERROR` | `userId` is not a UUID | `Invalid request` + `fieldErrors` |
| 404 | `NOT_FOUND` | User does not exist | `User not found: <userId>` |
| 409 | `CONFLICT` | Already friends | `userId: already a friend` |
| 409 | `CONFLICT` | A pending request already exists (either direction) | `userId: a friend request already exists` |
| 401 | `UNAUTHORIZED` / `INVALID_TOKEN` | Missing/invalid token | — |

### 2.2 List received requests

```
GET /api/friends/requests/received
GET /api/friends/requests/received?status=ACCEPTED
```

| Query param | Required | Default | Values |
| --- | --- | --- | --- |
| `status` | no | `PENDING` | `PENDING`, `ACCEPTED`, `REJECTED` |

Newest first. **Success — `200 OK`**: a JSON array of `FriendRequestResponse`
(same object shape as above):

```json
[
  {
    "id": "7b2f9d41-3c58-4f0a-9e21-6a8b7c9d0e1f",
    "requester": {
      "id": "6d5e4f3a-2b1c-4d0e-8f9a-0b1c2d3e4f5a",
      "displayName": "Alice",
      "image": null,
      "anonymous": false
    },
    "addressee": {
      "id": "2f1c0a9e-7c3b-4b6e-9f0a-1d2e3f4a5b6c",
      "displayName": "Bob",
      "image": null,
      "anonymous": false
    },
    "status": "PENDING",
    "createdAt": "2026-12-08T14:32:05.123456Z",
    "updatedAt": "2026-12-08T14:32:05.123456Z"
  }
]
```

Empty list → `[]`. Unknown `status` value → `400 VALIDATION_ERROR` with
`fieldErrors: { "status": "invalid value" }`.

### 2.3 List sent requests

```
GET /api/friends/requests/sent
GET /api/friends/requests/sent?status=PENDING
```

Same parameters, ordering, and response shape as **received** requests.

### 2.4 Accept a request

```
POST /api/friends/requests/{requestId}/accept
```

`requestId` is the `id` of the request row (not a user id). Only the addressee of that
request can accept it.

**Success — `200 OK`** (`FriendResponse`) — the *other* user becomes the friend:

```json
{
  "id": "6d5e4f3a-2b1c-4d0e-8f9a-0b1c2d3e4f5a",
  "displayName": "Alice",
  "image": null,
  "anonymous": false,
  "createdAt": "2026-12-08T14:32:05.123456Z"
}
```

> `id` here is the **friend's user id**, not the friendship row id.
> `createdAt` is when the request row was created (it is not changed by accepting).

**Errors**

| Status | When | Message example |
| --- | --- | --- |
| 404 | Request does not exist **or** is addressed to someone else | `FriendRequest not found: <requestId>` |
| 400 | Request is not `PENDING` | `requestId: only a pending request can be accepted` |
| 401 | Missing/invalid token | — |

### 2.5 Reject a request

```
POST /api/friends/requests/{requestId}/reject
```

**Success — `200 OK`** (`FriendRequestResponse`) — the updated request with
`"status": "REJECTED"` and a newer `updatedAt`:

```json
{
  "id": "7b2f9d41-3c58-4f0a-9e21-6a8b7c9d0e1f",
  "requester": {
    "id": "6d5e4f3a-2b1c-4d0e-8f9a-0b1c2d3e4f5a",
    "displayName": "Alice",
    "image": null,
    "anonymous": false
  },
  "addressee": {
    "id": "2f1c0a9e-7c3b-4b6e-9f0a-1d2e3f4a5b6c",
    "displayName": "Bob",
    "image": null,
    "anonymous": false
  },
  "status": "REJECTED",
  "createdAt": "2026-12-08T14:32:05.123456Z",
  "updatedAt": "2026-12-08T14:40:12.654321Z"
}
```

**Errors**

| Status | When | Message example |
| --- | --- | --- |
| 404 | Request does not exist **or** is addressed to someone else | `FriendRequest not found: <requestId>` |
| 400 | Request is not `PENDING` | `requestId: only a pending request can be rejected` |
| 401 | Missing/invalid token | — |

### 2.6 List my friends

```
GET /api/friends
```

Newest accepted friendship first.

**Success — `200 OK`** — an array of `FriendResponse`:

```json
[
  {
    "id": "6d5e4f3a-2b1c-4d0e-8f9a-0b1c2d3e4f5a",
    "displayName": "Alice",
    "image": "https://cdn.example.com/avatars/alice.png",
    "anonymous": false,
    "createdAt": "2026-12-01T09:15:44.001Z"
  },
  {
    "id": "8c3e0b52-4d69-4a1b-8c32-7b9c8d0e1f2a",
    "displayName": "Carol",
    "image": null,
    "anonymous": true,
    "createdAt": "2026-11-24T18:02:10.777Z"
  }
]
```

Empty list → `[]`. `id` is the friend's user id — use it as the key/identifier in the UI.
No online/offline field is included; presence is WebSocket-only (section 4).

### 2.7 Remove a friend

```
DELETE /api/friends/{userId}
```

`userId` = the friend's user id.

**Success — `204 No Content`**, empty body.

**Errors**

| Status | When | Message example |
| --- | --- | --- |
| 404 | Not an accepted friendship / unknown user | `Friend not found: <userId>` |
| 400 | `userId` is not a UUID | `Invalid request` + `fieldErrors` |
| 401 | Missing/invalid token | — |

### 2.8 Friend endpoint status-code recap

- `201` — request created
- `200` — list returned, request accepted, request rejected
- `204` — friend removed
- `400` — invalid UUID, self-request, acting on a non-pending request
- `401` — missing/invalid access token
- `404` — unknown user, unknown request, request addressed to someone else, friendship not found
- `409` — already friends, or a pending request already exists

---

## 3. Global chat

The global chat has **two channels**:

| Channel | Used for |
| --- | --- |
| REST `GET /api/v1/chat/global/messages` | Loading history / pagination |
| STOMP over WebSocket | Sending and receiving messages in real time |

### 3.1 REST — global chat history

```
GET /api/v1/chat/global/messages?page=0&size=20
Authorization: Bearer <accessToken>
```

| Query param | Required | Default | Notes |
| --- | --- | --- | --- |
| `page` | no | `0` | Zero-based. Negative → `400` |
| `size` | no | `20` | Clamped to `1…100` |

There is exactly **one** global conversation; no conversation id is ever sent. Messages are
returned **oldest first** (page 0 contains the oldest messages).

**Success — `200 OK`** (`PageResponse<ChatMessageResponse>`):

```json
{
  "content": [
    {
      "id": "c1a2b3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d",
      "conversationId": "11111111-2222-4333-8444-555555555555",
      "senderId": "6d5e4f3a-2b1c-4d0e-8f9a-0b1c2d3e4f5a",
      "senderName": "Alice",
      "content": "hello from alice",
      "createdAt": "2026-12-08T14:32:05.123456Z"
    },
    {
      "id": "d2b3c4e5-f6a7-4b8c-9d0e-1f2a3b4c5d6e",
      "conversationId": "11111111-2222-4333-8444-555555555555",
      "senderId": "2f1c0a9e-7c3b-4b6e-9f0a-1d2e3f4a5b6c",
      "senderName": "Bob",
      "content": "hey Alice",
      "createdAt": "2026-12-08T14:32:31.987654Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 2,
  "totalPages": 1
}
```

Empty history → `content: []`, `totalElements: 0`, `totalPages: 0`.

**Errors**

| Status | When | Message example |
| --- | --- | --- |
| 400 | `page < 0` | `page: must be >= 0` |
| 400 | `page`/`size` not a number | `Invalid request` + `fieldErrors` |
| 401 | Missing/invalid token | — |

`conversationId` is always the same value for the global chat. The frontend normally does
not need it; it is included for completeness.

### 3.2 WebSocket connection

| Setting | Value |
| --- | --- |
| Handshake endpoint | `/ws` (dev: `ws://localhost:4200/ws` through the proxy; backend: `ws://localhost:8080/ws`; production: `wss://<host>/ws`) |
| Protocol | STOMP 1.2 over a **native WebSocket** — SockJS is **not** enabled |
| Application prefix | `/app` |
| Broker prefixes | `/topic`, `/queue` |
| Allowed origins | `APP_CORS_ORIGIN` (default `http://localhost:4200`) |

The HTTP handshake itself is public, but the **STOMP `CONNECT` frame must carry the access
token**:

```
CONNECT
accept-version:1.2
heart-beat:0,0
Authorization:Bearer <accessToken>

^@
```

The token must be an **access** token. Refresh tokens, expired tokens, and malformed tokens
reject the `CONNECT` frame, and the connection fails/closes. Once accepted, the user is
bound to that STOMP session; the client does not send the token again.

### 3.3 STOMP destinations

| Direction | Destination | Purpose |
| --- | --- | --- |
| Client → server (`SEND`) | `/app/chat/global` | Post a message |
| Server → client (`SUBSCRIBE`) | `/topic/global-chat` | Receive broadcast messages |
| Server → client (`SUBSCRIBE`) | `/topic/global-presence` | Receive online/offline events |

Subscribe destinations have **no** `/app` prefix. Sends go to `/app/...`.

### 3.4 Sending a message

Send to `/app/chat/global`:

```json
{
  "content": "hello from alice"
}
```

- `content` is the **only** accepted field: `@NotBlank`, max **2000** characters.
- The backend trims the content.
- `senderId` / `senderName` must **not** be sent. The sender always comes from the
  authenticated session; extra fields are ignored.
- There is **no REST endpoint** for sending messages.
- Blank or oversized content is rejected and is neither persisted nor broadcast. Validate
  locally (non-empty after trim, ≤ 2000 chars) before sending.

### 3.5 Receiving messages

Every subscriber of `/topic/global-chat` — including the sender — receives the persisted
message:

```json
{
  "id": "c1a2b3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d",
  "conversationId": "11111111-2222-4333-8444-555555555555",
  "senderId": "6d5e4f3a-2b1c-4d0e-8f9a-0b1c2d3e4f5a",
  "senderName": "Alice",
  "content": "hello from alice",
  "createdAt": "2026-12-08T14:32:05.123456Z"
}
```

This is the same shape as the REST history items. Use `id` for de-duplication and as the
`track` key; there is no client-generated id and no optimistic message id.

Broadcasts happen only **after** the message is saved, so a received message can always be
loaded again through the REST history endpoint.

### 3.6 Minimal Angular client (`@stomp/stompjs`)

`@stomp/stompjs` is already a dependency of the frontend. Skeleton:

```ts
import { Client } from '@stomp/stompjs';
import { TokenStorage } from '../core/services/token-storage.service';

const client = new Client({
  brokerURL: `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws`,
  connectHeaders: {
    Authorization: `Bearer ${tokenStorage.getAccessToken()}`,
  },
  reconnectDelay: 5000,
  heartbeatIncoming: 0,
  heartbeatOutgoing: 0,
});

client.onConnect = () => {
  client.subscribe('/topic/global-chat', (frame) => {
    const message = JSON.parse(frame.body); // ChatMessageResponse
  });

  client.subscribe('/topic/global-presence', (frame) => {
    const event = JSON.parse(frame.body); // PresenceEvent
  });
};

client.onStompError = (frame) => {
  // CONNECT rejected (bad/expired token) or a server-side STOMP error
  console.error(frame.headers['message'], frame.body);
};

client.activate(); // connect
// client.deactivate(); // disconnect
```

Because the token is only read when connecting, reconnect with a **fresh** access token
after a token refresh.

### 3.7 Disconnect and reconnection behavior

- Closing the STOMP session (tab closed, `client.deactivate()`, network loss) ends that
  client's subscription. Other clients are not affected.
- Messages sent while a client is disconnected are **not queued** for it. On reconnect,
  fetch missed messages with the REST history endpoint.
- Reconnecting requires a new STOMP `CONNECT` with a valid access token, then re-subscribing
  to `/topic/global-chat` and `/topic/global-presence`. Subscriptions do not survive a
  connection.
- The token is validated only on `CONNECT`; an open session is not re-validated when the
  token expires.
- The broker is an in-memory simple broker: no durable subscriptions.

---

## 4. Online / offline presence

Presence **is implemented**, but only over WebSocket — there is no REST endpoint for it.

### 4.1 How it works

- Presence is tracked **in memory** on the server, per STOMP session.
- A user is **online** while at least one of their STOMP sessions is open.
- When the user's **first** session connects, `ONLINE` is broadcast.
- Opening extra tabs/devices does not broadcast again.
- When the user's **last** session disconnects, `OFFLINE` is broadcast.
- Nothing is persisted. A server restart starts from an empty presence list.
- Only users connected to the WebSocket (i.e. chat participants) appear online.

### 4.2 Presence destination

| Direction | Destination |
| --- | --- |
| Server → client (`SUBSCRIBE`) | `/topic/global-presence` |

There is no client → server presence destination and no presence request message.

### 4.3 Presence event payload

```json
{
  "userId": "6d5e4f3a-2b1c-4d0e-8f9a-0b1c2d3e4f5a",
  "displayName": "Alice",
  "status": "ONLINE"
}
```

Going offline:

```json
{
  "userId": "6d5e4f3a-2b1c-4d0e-8f9a-0b1c2d3e4f5a",
  "displayName": "Alice",
  "status": "OFFLINE"
}
```

Fields:

| Field | Type | Notes |
| --- | --- | --- |
| `userId` | UUID string | Stable identity — use this as the key |
| `displayName` | string | Display name at connect time |
| `status` | `ONLINE` \| `OFFLINE` | Current presence |

### 4.4 How the frontend identifies users

- Presence events carry `userId`, which matches:
  - `FriendResponse.id` (friend's user id),
  - `FriendUserSummary.id`,
  - `ChatMessageResponse.senderId`.
- Match on `userId`, **never** on `displayName` (names are not unique and can change).

### 4.5 Connection / disconnection / reconnection behavior

- **Connect:** after a successful STOMP `CONNECT`, the server broadcasts `ONLINE` for that
  user. The newly connected client normally subscribes after connecting, so it will usually
  **not** receive its own `ONLINE` event; other subscribers will.
- **Disconnect:** when the WebSocket session closes, `OFFLINE` is broadcast only if that was
  the user's last open session.
- **Reconnect:** connecting again broadcasts `ONLINE` again. Because the user receives no
  presence snapshot, the frontend should keep its own `userId → ONLINE/OFFLINE` map and
  update it from events.
- **Server restart:** presence resets to empty. Sessions that were open are lost; there is no
  `OFFLINE` broadcast for them, and clients that reconnect emit `ONLINE` again.

### 4.6 Important limitation

There is **no initial presence snapshot and no "list online users" REST endpoint**. A client
only learns about presence changes that happen after it subscribes. If you need the current
online set when the chat screen opens, the backend currently provides no way to fetch it:
treat users as unknown/offline until an `ONLINE` event arrives, or render presence only from
live events.

---

## 5. Not implemented (do not build against these)

The following are **not** exposed by the current backend and must not be assumed:

- REST endpoints for conversations or direct/private messages. `ConversationService` and
  `MessageService` exist internally, but no controller exposes them.
- Sending chat messages over REST.
- A REST endpoint returning online users, or any presence history/snapshot.
- Real-time notifications for friend requests, accepts, or removals (the friend system is
  REST-only; poll or refresh manually).
- A user search / "find user by name" endpoint. Friend requests require a `userId` that the
  frontend must already know (for example from a profile page or another feature).
- Typing indicators, read receipts, message editing/deletion, attachments in chat.
- Per-user presence in the friend list payload.

---

## 6. Quick reference

### REST

```
POST   /api/friends/requests/{userId}            201  FriendRequestResponse
GET    /api/friends/requests/received[?status=]  200  FriendRequestResponse[]
GET    /api/friends/requests/sent[?status=]      200  FriendRequestResponse[]
POST   /api/friends/requests/{requestId}/accept  200  FriendResponse
POST   /api/friends/requests/{requestId}/reject  200  FriendRequestResponse
GET    /api/friends                              200  FriendResponse[]
DELETE /api/friends/{userId}                     204  -
GET    /api/v1/chat/global/messages?page=&size=  200  PageResponse<ChatMessageResponse>
```

All require `Authorization: Bearer <accessToken>`.

### WebSocket

```
Handshake:  ws(s)://<host>/ws          (native WebSocket, no SockJS)
CONNECT:    Authorization: Bearer <accessToken>
SEND:       /app/chat/global           { "content": "..." }
SUBSCRIBE:  /topic/global-chat         ChatMessageResponse
SUBSCRIBE:  /topic/global-presence     PresenceEvent
```
