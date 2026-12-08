
import json
import queue
import threading
import uuid

import requests
import streamlit as st
import websocket

HTTP_URL = "http://localhost:8080"
WS_URL = "ws://localhost:8080/ws"


def stomp_frame(command, headers=None, body=""):
    headers = headers or {}
    lines = [command]

    for key, value in headers.items():
        lines.append(f"{key}:{value}")

    return "\n".join(lines) + "\n\n" + body + "\0"


class ChatClient:
    def __init__(self, token):
        self.token = token
        self.inbox = queue.Queue()
        self.connected = threading.Event()
        self.closed = threading.Event()
        self.error = None
        self.buffer = ""
        self.ws = None

    def start(self):
        self.ws = websocket.WebSocketApp(
            WS_URL,
            on_open=self.on_open,
            on_message=self.on_message,
            on_error=self.on_error,
            on_close=self.on_close,
        )

        thread = threading.Thread(
            target=self.ws.run_forever,
            daemon=True
        )
        thread.start()

        return self.connected.wait(timeout=10)

    def on_open(self, ws):
        ws.send(stomp_frame("CONNECT", {
            "accept-version": "1.2",
            "host": "localhost",
            "Authorization": f"Bearer {self.token}",
        }))

    def on_message(self, ws, message):
        self.buffer += message

        while "\0" in self.buffer:
            raw, self.buffer = self.buffer.split("\0", 1)
            raw = raw.lstrip("\n")

            if not raw.strip():
                continue

            header, separator, body = raw.partition("\n\n")

            if not separator:
                continue

            lines = header.split("\n")
            command = lines[0].strip()

            if command == "CONNECTED":
                self.connected.set()

                ws.send(stomp_frame("SUBSCRIBE", {
                    "id": f"sub-{uuid.uuid4()}",
                    "destination": "/topic/global-chat",
                    "ack": "auto",
                }))

                self.inbox.put({
                    "type": "SYSTEM",
                    "message": "Connected and subscribed to global chat"
                })

            elif command == "MESSAGE":
                try:
                    data = json.loads(body)
                    self.inbox.put({
                        "type": "MESSAGE",
                        "data": data
                    })
                except json.JSONDecodeError:
                    self.inbox.put({
                        "type": "ERROR",
                        "message": f"Invalid message JSON: {body}"
                    })

            elif command == "ERROR":
                self.error = body
                self.inbox.put({
                    "type": "ERROR",
                    "message": body
                })

    def on_error(self, ws, error):
        self.error = str(error)
        self.inbox.put({
            "type": "ERROR",
            "message": str(error)
        })

    def on_close(self, ws, code, message):
        self.closed.set()
        self.inbox.put({
            "type": "SYSTEM",
            "message": "WebSocket disconnected"
        })

    def send_message(self, content):
        if not self.connected.is_set() or self.closed.is_set():
            raise RuntimeError("Not connected")

        self.ws.send(stomp_frame("SEND", {
            "destination": "/app/chat/global",
            "content-type": "application/json",
        }, json.dumps({"content": content})))

    def disconnect(self):
        if self.ws:
            try:
                self.ws.send(stomp_frame("DISCONNECT"))
            except Exception:
                pass
            self.ws.close()


st.set_page_config(page_title="AtlasMatch Chat Tester", page_icon="💬")
st.title("AtlasMatch — WebSocket Tester")
st.caption("Python client · STOMP 1.2 · Spring Boot")

if "token" not in st.session_state:
    st.session_state.token = None

if "chat" not in st.session_state:
    st.session_state.chat = None

if "messages" not in st.session_state:
    st.session_state.messages = []

if "email" not in st.session_state:
    st.session_state.email = ""


# LOGIN
if not st.session_state.token:
    st.subheader("Login")

    with st.form("login_form"):
        email = st.text_input("Email")
        password = st.text_input("Password", type="password")
        login = st.form_submit_button("Login")

    if login:
        try:
            response = requests.post(
                f"{HTTP_URL}/api/v1/auth/login",
                json={"email": email, "password": password},
                timeout=10
            )

            response.raise_for_status()
            data = response.json()

            st.session_state.token = data["accessToken"]
            st.session_state.email = email
            st.rerun()

        except requests.RequestException as error:
            st.error(f"Login failed: {error}")
        except (KeyError, ValueError):
            st.error("Unexpected login response. Check your API response format.")


# CHAT
else:
    st.success(f"Logged in as {st.session_state.email}")

    client = st.session_state.chat

    if client is None:
        if st.button("Connect to WebSocket"):
            new_client = ChatClient(st.session_state.token)

            with st.spinner("Connecting..."):
                success = new_client.start()

            if success:
                st.session_state.chat = new_client
                st.rerun()
            else:
                new_client.disconnect()
                st.error(
                    f"Connection failed: {new_client.error or 'No CONNECTED response'}"
                )

    else:
        if client.closed.is_set():
            st.error("WebSocket disconnected")
        elif client.connected.is_set():
            st.success("WebSocket connected · Subscribed to global chat")
        else:
            st.warning("Connecting...")

        @st.fragment(run_every="1s")
        def chat_panel():
            while True:
                try:
                    event = client.inbox.get_nowait()
                    if event["type"] == "MESSAGE":
                        st.session_state.messages.append(event["data"])
                    elif event["type"] == "ERROR":
                        st.error(event["message"])
                    else:
                        st.info(event["message"])
                except queue.Empty:
                    break

            st.subheader("Global Chat")

            for message in st.session_state.messages:
                sender = message.get("senderName", "Unknown")
                content = message.get("content", "")
                created = message.get("createdAt", "")

                with st.chat_message("user"):
                    st.markdown(f"**{sender}**")
                    st.write(content)
                    if created:
                        st.caption(created)

            with st.form("send_form", clear_on_submit=True):
                content = st.text_input("Write a message...")
                submitted = st.form_submit_button("Send")

                if submitted:
                    content = content.strip()

                    if not content:
                        st.warning("Message cannot be empty")
                    elif len(content) > 2000:
                        st.warning("Maximum message length is 2000 characters")
                    else:
                        try:
                            client.send_message(content)
                        except Exception as error:
                            st.error(f"Send failed: {error}")

        chat_panel()

        if st.button("Disconnect"):
            client.disconnect()
            st.session_state.chat = None
            st.session_state.messages = []
            st.rerun()

    if st.button("Logout"):
        if st.session_state.chat:
            st.session_state.chat.disconnect()

        st.session_state.chat = None
        st.session_state.token = None
        st.session_state.messages = []
        st.session_state.email = ""
        st.rerun()
