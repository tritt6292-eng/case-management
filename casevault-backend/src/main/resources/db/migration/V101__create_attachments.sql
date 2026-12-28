CREATE TABLE attachments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    case_file_id BIGINT NOT NULL,
    previous_version_id BIGINT,

    original_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL,
    file_type VARCHAR(100) NOT NULL,

    file_size BIGINT NOT NULL,
    file_hash CHAR(64) NOT NULL,

    description VARCHAR(500),

    uploaded_by BIGINT NOT NULL,
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ,

    CONSTRAINT attachments_stored_name_key
        UNIQUE (stored_name),

    CONSTRAINT attachments_case_file_id_fkey
        FOREIGN KEY (case_file_id)
        REFERENCES case_files(id),

    CONSTRAINT attachments_previous_version_id_fkey
        FOREIGN KEY (previous_version_id)
        REFERENCES attachments(id),

    CONSTRAINT attachments_uploaded_by_fkey
        FOREIGN KEY (uploaded_by)
        REFERENCES users(id),

    CONSTRAINT attachments_file_size_check
        CHECK (file_size >= 0),

    CONSTRAINT attachments_file_hash_check
        CHECK (file_hash ~ '^[0-9a-f]{64}$')
);

COMMENT ON TABLE attachments IS
'Tài liệu: tệp ảnh, video, tài liệu kèm metadata và mã băm';

CREATE INDEX idx_attachments_case
ON attachments(case_file_id);