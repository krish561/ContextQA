CREATE INDEX IF NOT EXISTS idx_nodes_content_english
    ON nodes USING gin (to_tsvector('english', content))
    WHERE node_type = 'leaf' AND content IS NOT NULL;
