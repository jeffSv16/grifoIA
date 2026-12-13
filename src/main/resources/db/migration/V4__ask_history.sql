create table ask_history (
    id uuid primary key,
    at timestamptz not null,
    question text not null,
    status text not null,
    answer text,
    provider text,
    reason text,
    message text
);

create index ask_history_at_idx on ask_history (at desc);
