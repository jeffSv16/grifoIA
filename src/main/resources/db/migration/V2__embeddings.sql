create extension if not exists vector;

alter table chunk add column embedding vector(1536);

create index chunk_embedding_hnsw_idx on chunk using hnsw (embedding vector_cosine_ops);
