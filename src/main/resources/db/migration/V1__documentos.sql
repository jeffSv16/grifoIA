create table document (
    id uuid primary key,
    title text not null,
    source_name text not null,
    characters integer not null,
    created_at timestamptz not null
);

create table chunk (
    id uuid primary key,
    document_id uuid not null references document (id),
    position integer not null,
    text text not null,
    unique (document_id, position)
);

create index chunk_document_id_idx on chunk (document_id);
