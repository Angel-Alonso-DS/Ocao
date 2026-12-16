CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE projects (
	id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
	name TEXT NOT NULL,
	api_key_hash VARCHAR(64) NOT NULL UNIQUE,
	key_prefix VARCHAR(12) NOT NULL,
	rate_limit_rpm INT NOT NULL CONSTRAINT chk_rate_limit_rpm 
		CHECK(rate_limit_rpm > 0),
	monthly_budget_usd NUMERIC(10,4),
	is_active BOOLEAN NOT NULL DEFAULT TRUE,
	created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE semantic_cache (
	id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
	project_id UUID NOT NULL,
	prompt_hash VARCHAR(64) NOT NULL,
	prompt_text TEXT NOT NULL,
	response_json JSONB NOT NULL,
	model VARCHAR(255) NOT NULL,
	embedding vector(768) NOT NULL,
	expires_at TIMESTAMPTZ NOT NULL,

	CONSTRAINT fk_project FOREIGN KEY (project_id)
		REFERENCES projects(id) ON DELETE CASCADE
);

CREATE TABLE request_logs (	
	id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
	project_id UUID NOT NULL,
	trace_id UUID NOT NULL,
	model VARCHAR(255),
	cache_status VARCHAR(16) NOT NULL CONSTRAINT chk_cache_status 
		CHECK(cache_status IN ('HIT','MISS','BYPASS')),
	pii_redacted_count INT NOT NULL DEFAULT 0,
	prompt_tokens INT NOT NULL DEFAULT 0,
	completion_tokens INT NOT NULL DEFAULT 0,
	estimated_cost_usd NUMERIC(12,6) NOT NULL CONSTRAINT chk_estimated_cost_usd 
		CHECK(estimated_cost_usd >= 0),
	latency_ms INT NOT NULL,
	status_code INT NOT NULL,
	created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

	CONSTRAINT fk_project FOREIGN KEY (project_id)
		REFERENCES projects(id) ON DELETE RESTRICT
);

CREATE INDEX idx_request_log_project_id_created_at 
ON request_logs (project_id, created_at DESC);

CREATE INDEX idx_semantic_cache_project_id_model_prompt_hash 
ON semantic_cache (project_id, model, prompt_hash);

CREATE INDEX idx_semantic_cache_embedding 
ON semantic_cache USING hnsw (embedding vector_cosine_ops) 
WITH (m = 16, ef_construction = 64);
