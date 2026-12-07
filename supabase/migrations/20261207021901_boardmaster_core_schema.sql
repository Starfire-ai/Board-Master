create extension if not exists pgcrypto;

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  username text unique,
  display_name text,
  avatar_url text,
  bio text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint profiles_username_format check (username is null or username ~ '^[A-Za-z0-9_]{3,24}$')
);

create table if not exists public.friendships (
  id uuid primary key default gen_random_uuid(),
  requester_id uuid not null references auth.users(id) on delete cascade,
  addressee_id uuid not null references auth.users(id) on delete cascade,
  status text not null default 'pending' check (status in ('pending','accepted','declined','blocked')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint friendships_not_self check (requester_id <> addressee_id),
  constraint friendships_unique_pair unique (requester_id, addressee_id)
);

create table if not exists public.game_sessions (
  id uuid primary key default gen_random_uuid(),
  game_type text not null check (game_type in ('chess','draughts','go')),
  variant text not null default 'standard',
  status text not null default 'waiting' check (status in ('waiting','active','completed','abandoned','cancelled')),
  visibility text not null default 'private' check (visibility in ('private','public')),
  created_by uuid not null references auth.users(id) on delete cascade,
  player_one_id uuid references auth.users(id) on delete set null,
  player_two_id uuid references auth.users(id) on delete set null,
  rated boolean not null default false,
  time_control jsonb not null default '{}'::jsonb,
  game_state jsonb not null default '{}'::jsonb,
  result text check (result is null or result in ('player_one_win','player_two_win','draw','abandoned')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  started_at timestamptz,
  finished_at timestamptz,
  constraint game_sessions_distinct_players check (player_one_id is null or player_two_id is null or player_one_id <> player_two_id)
);

create table if not exists public.game_moves (
  id bigint generated always as identity primary key,
  session_id uuid not null references public.game_sessions(id) on delete cascade,
  ply integer not null check (ply > 0),
  actor_id uuid references auth.users(id) on delete set null,
  move_data jsonb not null,
  resulting_state jsonb,
  created_at timestamptz not null default now(),
  constraint game_moves_session_ply_unique unique (session_id, ply)
);

create table if not exists public.player_ratings (
  id uuid primary key default gen_random_uuid(),
  player_id uuid not null references auth.users(id) on delete cascade,
  game_type text not null check (game_type in ('chess','draughts','go')),
  variant text not null default 'standard',
  rating_system text not null default 'glicko2',
  rating numeric(8,2) not null default 1500,
  rating_deviation numeric(8,2),
  volatility numeric(8,5),
  games_played integer not null default 0 check (games_played >= 0),
  wins integer not null default 0 check (wins >= 0),
  losses integer not null default 0 check (losses >= 0),
  draws integer not null default 0 check (draws >= 0),
  updated_at timestamptz not null default now(),
  constraint player_ratings_unique unique (player_id, game_type, variant)
);

create table if not exists public.tournaments (
  id uuid primary key default gen_random_uuid(),
  organizer_id uuid not null references auth.users(id) on delete cascade,
  name text not null check (length(trim(name)) between 3 and 80),
  description text,
  game_type text not null check (game_type in ('chess','draughts','go')),
  variant text not null default 'standard',
  format text not null check (format in ('single_elimination','double_elimination','round_robin','swiss')),
  visibility text not null default 'public' check (visibility in ('public','private')),
  status text not null default 'draft' check (status in ('draft','registration_open','in_progress','completed','cancelled')),
  settings jsonb not null default '{}'::jsonb,
  starts_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.tournament_participants (
  tournament_id uuid not null references public.tournaments(id) on delete cascade,
  player_id uuid not null references auth.users(id) on delete cascade,
  seed integer,
  status text not null default 'registered' check (status in ('registered','checked_in','active','eliminated','withdrawn')),
  joined_at timestamptz not null default now(),
  primary key (tournament_id, player_id)
);

create table if not exists public.lesson_progress (
  id uuid primary key default gen_random_uuid(),
  player_id uuid not null references auth.users(id) on delete cascade,
  game_type text not null check (game_type in ('chess','draughts','go')),
  lesson_key text not null,
  completed boolean not null default false,
  score numeric(6,2),
  progress jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now(),
  constraint lesson_progress_unique unique (player_id, game_type, lesson_key)
);

create table if not exists public.achievements (
  id text primary key,
  title text not null,
  description text not null,
  game_type text check (game_type is null or game_type in ('chess','draughts','go')),
  criteria jsonb not null default '{}'::jsonb
);

create table if not exists public.player_achievements (
  player_id uuid not null references auth.users(id) on delete cascade,
  achievement_id text not null references public.achievements(id) on delete cascade,
  earned_at timestamptz not null default now(),
  primary key (player_id, achievement_id)
);

create index if not exists game_sessions_lobby_idx on public.game_sessions (game_type, status, visibility, created_at desc);
create index if not exists game_sessions_player_one_idx on public.game_sessions (player_one_id, created_at desc);
create index if not exists game_sessions_player_two_idx on public.game_sessions (player_two_id, created_at desc);
create index if not exists game_moves_session_ply_idx on public.game_moves (session_id, ply);
create index if not exists friendships_addressee_idx on public.friendships (addressee_id, status);
create index if not exists tournament_status_idx on public.tournaments (status, starts_at);
create index if not exists tournament_participants_player_idx on public.tournament_participants (player_id, joined_at desc);

alter table public.profiles enable row level security;
alter table public.friendships enable row level security;
alter table public.game_sessions enable row level security;
alter table public.game_moves enable row level security;
alter table public.player_ratings enable row level security;
alter table public.tournaments enable row level security;
alter table public.tournament_participants enable row level security;
alter table public.lesson_progress enable row level security;
alter table public.achievements enable row level security;
alter table public.player_achievements enable row level security;

create policy "profiles_read_authenticated" on public.profiles for select to authenticated using (true);
create policy "profiles_insert_self" on public.profiles for insert to authenticated with check ((select auth.uid()) = id);
create policy "profiles_update_self" on public.profiles for update to authenticated using ((select auth.uid()) = id) with check ((select auth.uid()) = id);

create policy "friendships_read_participant" on public.friendships for select to authenticated using ((select auth.uid()) in (requester_id, addressee_id));
create policy "friendships_request_self" on public.friendships for insert to authenticated with check (requester_id = (select auth.uid()) and status = 'pending');
create policy "friendships_respond_as_addressee" on public.friendships for update to authenticated using (addressee_id = (select auth.uid())) with check (addressee_id = (select auth.uid()));

create policy "game_sessions_read_participant_or_lobby" on public.game_sessions for select to authenticated using (
  created_by = (select auth.uid()) or player_one_id = (select auth.uid()) or player_two_id = (select auth.uid())
  or (visibility = 'public' and status = 'waiting')
);
create policy "game_moves_read_participants" on public.game_moves for select to authenticated using (
  exists (select 1 from public.game_sessions s where s.id = game_moves.session_id and (select auth.uid()) in (s.created_by, s.player_one_id, s.player_two_id))
);

create policy "player_ratings_read_authenticated" on public.player_ratings for select to authenticated using (true);

create policy "tournaments_read_public_or_organizer" on public.tournaments for select to authenticated using (visibility = 'public' or organizer_id = (select auth.uid()));
create policy "tournaments_create_self" on public.tournaments for insert to authenticated with check (organizer_id = (select auth.uid()));
create policy "tournaments_update_organizer" on public.tournaments for update to authenticated using (organizer_id = (select auth.uid())) with check (organizer_id = (select auth.uid()));

create policy "tournament_participants_read" on public.tournament_participants for select to authenticated using (
  player_id = (select auth.uid()) or exists (select 1 from public.tournaments t where t.id = tournament_participants.tournament_id and t.visibility = 'public')
);
create policy "tournament_participants_join_self" on public.tournament_participants for insert to authenticated with check (
  player_id = (select auth.uid()) and exists (select 1 from public.tournaments t where t.id = tournament_participants.tournament_id and t.visibility = 'public' and t.status = 'registration_open')
);

create policy "lesson_progress_read_self" on public.lesson_progress for select to authenticated using (player_id = (select auth.uid()));
create policy "lesson_progress_insert_self" on public.lesson_progress for insert to authenticated with check (player_id = (select auth.uid()));
create policy "lesson_progress_update_self" on public.lesson_progress for update to authenticated using (player_id = (select auth.uid())) with check (player_id = (select auth.uid()));

create policy "achievements_read_authenticated" on public.achievements for select to authenticated using (true);
create policy "player_achievements_read_self" on public.player_achievements for select to authenticated using (player_id = (select auth.uid()));

grant usage on schema public to authenticated;
grant select, insert, update on public.profiles to authenticated;
grant select, insert, update on public.friendships to authenticated;
grant select on public.game_sessions, public.game_moves, public.player_ratings, public.tournaments, public.tournament_participants, public.achievements, public.player_achievements to authenticated;
grant insert, update on public.tournaments to authenticated;
grant select, insert, update on public.lesson_progress to authenticated;
grant usage, select on all sequences in schema public to authenticated;
