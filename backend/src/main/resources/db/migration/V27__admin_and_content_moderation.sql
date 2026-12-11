ALTER TABLE users
    ADD COLUMN is_enabled BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE trips
    ADD COLUMN deleted_at TIMESTAMPTZ;

ALTER TABLE chat_messages
    ADD COLUMN deleted_at TIMESTAMPTZ;

ALTER TABLE discussions
    ADD COLUMN deleted_at TIMESTAMPTZ;

ALTER TABLE discussion_replies
    ADD COLUMN deleted_at TIMESTAMPTZ;

ALTER TABLE community_channels
    ALTER COLUMN created_by DROP NOT NULL;

ALTER TABLE community_channels
    DROP CONSTRAINT IF EXISTS community_channels_created_by_fkey;

ALTER TABLE community_channels
    ADD CONSTRAINT community_channels_created_by_fkey
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL;
