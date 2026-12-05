CREATE TABLE uploaded_images (
    id uuid PRIMARY KEY,
    content_type varchar(32) NOT NULL,
    content bytea NOT NULL,
    owner_type varchar(32) NOT NULL,
    owner_id uuid NOT NULL,
    user_id uuid REFERENCES users(id) ON DELETE CASCADE,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_uploaded_images_owner UNIQUE (owner_type, owner_id)
);
