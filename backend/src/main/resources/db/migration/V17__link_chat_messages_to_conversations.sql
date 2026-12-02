-- V15 reshaped chat_messages into a flat message stream before conversations
-- existed. New messages belong to a conversation so access can be checked
-- against its participants. The column stays nullable because pre-conversation
-- rows cannot be attributed to a thread; the service always sets it.
alter table chat_messages
    add column conversation_id uuid references conversations (id) on delete cascade;

create index idx_chat_messages_conversation_created
    on chat_messages (conversation_id, created_at);
