-- =====================================================
-- V1 - Criação das tabelas principais
-- =====================================================

CREATE TABLE file_upload (
    id              VARCHAR(36)     NOT NULL PRIMARY KEY,
    original_filename VARCHAR(500)  NOT NULL,
    status          VARCHAR(30)     NOT NULL DEFAULT 'EM_PROCESSAMENTO',
    error_message   VARCHAR(2000),
    total_lines     BIGINT          DEFAULT 0,
    processed_lines BIGINT          DEFAULT 0,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP       DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE record_summary (
    id              BIGINT          AUTO_INCREMENT PRIMARY KEY,
    file_upload_id  VARCHAR(36)     NOT NULL,
    record_code     VARCHAR(100)    NOT NULL,
    total           BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT fk_record_summary_file_upload
        FOREIGN KEY (file_upload_id) REFERENCES file_upload(id),
    CONSTRAINT uk_file_record UNIQUE (file_upload_id, record_code)
);

CREATE INDEX idx_record_summary_file_upload_id ON record_summary(file_upload_id);
