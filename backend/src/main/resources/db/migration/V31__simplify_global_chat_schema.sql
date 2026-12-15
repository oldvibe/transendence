-- The application only has one shared global conversation. It has no owner
-- and no participant rows, so remove the unused membership table, the unused
-- created_by column, and the never-used DIRECT/GROUP conversation types.
drop table if exists conversation_participants;

drop index if exists idx_conversations_created_by;
alter table conversations drop column if exists created_by;

alter table conversations drop constraint if exists ck_conversations_type;
alter table conversations
    add constraint ck_conversations_type
    check (type = 'GLOBAL');
