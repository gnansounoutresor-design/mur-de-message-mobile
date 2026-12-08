-- Base indépendante de l'application mobile « Mur de Messages ».
-- À exécuter dans un nouveau projet Supabase, jamais dans la base du site web.

create extension if not exists pgcrypto;

create table if not exists public.mobile_walls (
  id uuid primary key default gen_random_uuid(),
  slug text not null unique check (slug ~ '^[a-z0-9-]{3,64}$'),
  title text not null default 'Mur de Messages',
  theme_key text not null default 'auto',
  is_public boolean not null default true,
  created_at timestamptz not null default now()
);

create table if not exists public.mobile_messages (
  id uuid primary key default gen_random_uuid(),
  wall_id uuid not null references public.mobile_walls(id) on delete cascade,
  nickname text not null check (char_length(nickname) between 3 and 40),
  body text not null default '' check (char_length(body) <= 2000),
  photo_path text,
  moderation_status text not null default 'visible' check (moderation_status in ('visible','pending','hidden')),
  created_at timestamptz not null default now(),
  check (char_length(body) > 0 or photo_path is not null)
);

create table if not exists public.mobile_reactions (
  message_id uuid not null references public.mobile_messages(id) on delete cascade,
  visitor_id text not null check (char_length(visitor_id) between 8 and 128),
  emoji text not null check (emoji in ('👍','❤️','😂','😮','😢','🎉','🔥','👏')),
  created_at timestamptz not null default now(),
  primary key (message_id, visitor_id, emoji)
);

create table if not exists public.mobile_devices (
  id uuid primary key default gen_random_uuid(),
  wall_id uuid references public.mobile_walls(id) on delete cascade,
  platform text not null check (platform in ('android','ios')),
  push_token text not null unique,
  created_at timestamptz not null default now(),
  last_seen_at timestamptz not null default now()
);

create index if not exists mobile_messages_wall_created_idx on public.mobile_messages(wall_id, created_at desc);
create index if not exists mobile_messages_status_idx on public.mobile_messages(moderation_status);
create index if not exists mobile_reactions_message_idx on public.mobile_reactions(message_id);

alter table public.mobile_walls enable row level security;
alter table public.mobile_messages enable row level security;
alter table public.mobile_reactions enable row level security;
alter table public.mobile_devices enable row level security;

create policy "public can read public mobile walls" on public.mobile_walls for select using (is_public = true);
create policy "public can read visible mobile messages" on public.mobile_messages for select using (
  moderation_status = 'visible' and exists (select 1 from public.mobile_walls w where w.id = wall_id and w.is_public = true)
);
create policy "public can publish mobile messages" on public.mobile_messages for insert with check (
  moderation_status = 'visible' and exists (select 1 from public.mobile_walls w where w.id = wall_id and w.is_public = true)
);
create policy "public can read mobile reactions" on public.mobile_reactions for select using (true);
create policy "public can add one mobile reaction" on public.mobile_reactions for insert with check (true);
create policy "device can register for push" on public.mobile_devices for insert with check (true);
create policy "device can refresh push registration" on public.mobile_devices for update using (true) with check (true);

insert into public.mobile_walls (slug, title, theme_key)
values ('general', 'Mur de Messages', 'auto')
on conflict (slug) do nothing;

-- Le temps réel est activé pour que les messages et réactions apparaissent sans rechargement.
alter publication supabase_realtime add table public.mobile_messages;
alter publication supabase_realtime add table public.mobile_reactions;
