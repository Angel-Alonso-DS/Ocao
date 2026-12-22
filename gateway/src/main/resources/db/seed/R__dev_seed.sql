INSERT INTO projects (
    id, name, api_key_hash, key_prefix, rate_limit_rpm, monthly_budget_usd, is_active, created_at
) VALUES (
             gen_random_uuid(),
             'Ocao Dev Local',
             encode(sha256('sk-ocao-dev-123456'::bytea), 'hex'),
             'sk-ocao-dev-',
             10,
             5.0000,
             true,
             now()
         );
