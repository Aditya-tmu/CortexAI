-- Cortex.ai PostgreSQL schema (requires pgvector extension)

create extension if not exists vector;

-- Users
create table if not exists users (
  id uuid primary key default gen_random_uuid(),
  email varchar(255) unique not null,
  password_hash varchar(255) not null,
  display_name varchar(100),
  plan_tier varchar(20) not null default 'free',
  created_at timestamp not null default now()
);

-- Sources
create table if not exists sources (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references users(id) on delete cascade,
  type varchar(20) not null, -- 'text' | 'pdf' | 'image' | 'audio' | 'web_clip'
  original_filename varchar(255),
  storage_url text,
  raw_text text,
  created_at timestamp not null default now()
);

-- Notes
create table if not exists notes (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references users(id) on delete cascade,
  source_id uuid references sources(id) on delete set null,
  title varchar(255),
  content text not null,
  created_at timestamp not null default now(),
  updated_at timestamp not null default now()
);

-- Note chunks (vector store)
create table if not exists note_chunks (
  id uuid primary key default gen_random_uuid(),
  note_id uuid not null references notes(id) on delete cascade,
  chunk_index integer not null,
  chunk_text text not null,
  embedding vector(768),
  created_at timestamp not null default now()
);

create index if not exists note_chunks_embedding_idx
  on note_chunks using ivfflat (embedding vector_cosine_ops) with (lists = 100);

-- Tags
create table if not exists tags (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references users(id) on delete cascade,
  name varchar(50) not null
);

create table if not exists note_tags (
  note_id uuid references notes(id) on delete cascade,
  tag_id uuid references tags(id) on delete cascade,
  primary key (note_id, tag_id)
);

-- Conversations (RAG history)
create table if not exists conversations (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references users(id) on delete cascade,
  question text not null,
  answer text not null,
  source_note_ids uuid[],
  created_at timestamp not null default now()
);

create index if not exists idx_notes_user on notes(user_id);
create index if not exists idx_sources_user on sources(user_id);
create index if not exists idx_chunks_note on note_chunks(note_id);
create index if not exists idx_conversations_user on conversations(user_id);
