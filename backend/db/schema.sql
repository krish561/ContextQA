-- Documents (the seeds/plants)
CREATE TABLE documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title TEXT NOT NULL,
    filename TEXT,
    uploaded_at TIMESTAMPTZ DEFAULT NOW(),
    metadata JSONB DEFAULT '{}'::jsonb,
    status VARCHAR(20) DEFAULT 'germinating' -- germinating|sprouted|grown|failed
);

-- Hierarchical nodes (stem/branches/leaves)
CREATE TABLE nodes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    doc_id UUID REFERENCES documents(id) ON DELETE CASCADE,
    parent_id UUID REFERENCES nodes(id),
    node_type VARCHAR(10) NOT NULL, -- 'stem'|'branch'|'leaf'
    title TEXT,
    content TEXT, -- null for stem/branch, populated for leaf
    chunk_index INT, -- position within parent (for leaves)
    path TEXT NOT NULL, -- materialized path: '/doc_id/node_id/...'
    metadata JSONB DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ DEFAULT NOW()
);
CREATE INDEX idx_nodes_path ON nodes USING btree(path);
CREATE INDEX idx_nodes_doc ON nodes(doc_id);
CREATE INDEX idx_nodes_parent ON nodes(parent_id);

-- Embeddings (separate to allow re-embedding)
CREATE TABLE embeddings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    node_id UUID REFERENCES nodes(id) ON DELETE CASCADE,
    embedding vector(384), -- default MiniLM dimension
    model_name VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW()
);
CREATE INDEX idx_embeddings_node ON embeddings(node_id);
-- HNSW index for fast ANN search
CREATE INDEX idx_embeddings_vector ON embeddings
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- Cross-document edges (grafts)
CREATE TABLE edges (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    from_node UUID REFERENCES nodes(id) ON DELETE CASCADE,
    to_node UUID REFERENCES nodes(id) ON DELETE CASCADE,
    edge_type VARCHAR(50) DEFAULT 'graft', -- graft|citation|synonym
    weight DOUBLE PRECISION DEFAULT 1.0,
    metadata JSONB DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ DEFAULT NOW()
);
CREATE INDEX idx_edges_from ON edges(from_node);
CREATE INDEX idx_edges_to ON edges(to_node);

-- Entities (optional: detected entities for graph boost)
CREATE TABLE entities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL,
    entity_type VARCHAR(50), -- person|org|location|concept
    metadata JSONB DEFAULT '{}'::jsonb
);
CREATE INDEX idx_entities_name ON entities(name);

CREATE TABLE chunk_entities (
    chunk_id UUID REFERENCES nodes(id) ON DELETE CASCADE,
    entity_id UUID REFERENCES entities(id) ON DELETE CASCADE,
    relevance_score REAL DEFAULT 1.0,
    PRIMARY KEY (chunk_id, entity_id)
);

-- Model registry
CREATE TABLE resources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    kind VARCHAR(20) NOT NULL, -- 'local'|'remote'
    provider VARCHAR(50), -- 'onnx'|'nim'|'openai'|'ollama'
    capabilities JSONB, -- {"embedding": true, "generation": false}
    config JSONB, -- API keys, endpoints, file paths
    priority INT DEFAULT 10, -- lower = higher priority
    resource_cost JSONB, -- {"ram_mb": 2048, "latency_ms": 500}
    status VARCHAR(20) DEFAULT 'active', -- active|disabled|error
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Ingestion job tracking
CREATE TABLE ingestion_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    doc_id UUID REFERENCES documents(id) ON DELETE CASCADE,
    embedding_model VARCHAR(100),
    status VARCHAR(20) DEFAULT 'running', -- running|completed|failed|partial
    started_at TIMESTAMPTZ DEFAULT NOW(),
    finished_at TIMESTAMPTZ,
    stats JSONB, -- {"chunks": 42, "sections": 5, "errors": []}
    error_log TEXT,
    retry_of_run_id UUID REFERENCES ingestion_runs(id),
    attempt_no INTEGER NOT NULL DEFAULT 1
);
CREATE INDEX idx_runs_document ON ingestion_runs(doc_id);
