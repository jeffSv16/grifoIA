create table usage_entry (
    id uuid primary key,
    at timestamptz not null,
    status text not null,
    provider text,
    prompt_version text not null,
    citation_count integer not null,
    prompt_tokens integer,
    completion_tokens integer
);

create index usage_entry_at_idx on usage_entry (at);
