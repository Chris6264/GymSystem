CREATE TABLE IF NOT EXISTS public.revoked_tokens (token_id VARCHAR(255) PRIMARY KEY, expires_at TIMESTAMP WITH TIME ZONE NOT NULL);

CREATE INDEX IF NOT EXISTS idx_revoked_tokens_expires_at ON public.revoked_tokens (expires_at);