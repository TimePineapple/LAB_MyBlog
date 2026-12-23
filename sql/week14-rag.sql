USE myblog;

CREATE TABLE IF NOT EXISTS rag_chunk (
    article_id BIGINT NOT NULL,
    chunk_index INT UNSIGNED NOT NULL,
    title VARCHAR(200) NOT NULL,
    excerpt TEXT NOT NULL,
    embedding_model VARCHAR(191) NOT NULL,
    embedding JSON NOT NULL,
    PRIMARY KEY (article_id, chunk_index),
    CONSTRAINT fk_rag_chunk_article FOREIGN KEY (article_id) REFERENCES article (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
