drop policy if exists "friendships_permanent_users_only_insert" on public.friendships;
create policy "friendships_permanent_users_only_insert" on public.friendships
  as restrictive for insert to authenticated
  with check (((select auth.jwt())->>'is_anonymous')::boolean is false);

drop policy if exists "friendships_permanent_users_only_update" on public.friendships;
create policy "friendships_permanent_users_only_update" on public.friendships
  as restrictive for update to authenticated
  using (((select auth.jwt())->>'is_anonymous')::boolean is false)
  with check (((select auth.jwt())->>'is_anonymous')::boolean is false);

drop policy if exists "tournaments_permanent_users_only_insert" on public.tournaments;
create policy "tournaments_permanent_users_only_insert" on public.tournaments
  as restrictive for insert to authenticated
  with check (((select auth.jwt())->>'is_anonymous')::boolean is false);

drop policy if exists "tournaments_permanent_users_only_update" on public.tournaments;
create policy "tournaments_permanent_users_only_update" on public.tournaments
  as restrictive for update to authenticated
  using (((select auth.jwt())->>'is_anonymous')::boolean is false)
  with check (((select auth.jwt())->>'is_anonymous')::boolean is false);

drop policy if exists "tournament_participants_permanent_users_only_insert" on public.tournament_participants;
create policy "tournament_participants_permanent_users_only_insert" on public.tournament_participants
  as restrictive for insert to authenticated
  with check (((select auth.jwt())->>'is_anonymous')::boolean is false);
