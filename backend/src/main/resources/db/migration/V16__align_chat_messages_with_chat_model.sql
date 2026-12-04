-- Align chat_messages with the WebSocket chat model: one flat message stream
-- identified by its sender. V14 created this table for channel-scoped chat, so
-- reshape it in place here — Flyway migrations are append-only and V14 must not
-- be edited. Renaming (rather than recreating) keeps already stored messages.
drop index if exists idx_chat_messages_channel_created;

alter table chat_messages
    drop column channel_id;

alter table chat_messages
    rename column author_id to sender_id;

alter table chat_messages
    rename column body to content;

create index idx_chat_messages_sender on chat_messages (sender_id);
create index idx_chat_messages_created_at on chat_messages (created_at);
