-- BoardMaster now supports Chess and Draughts only.
-- NOT VALID preserves any historical Go rows while enforcing the new scope
-- for all new or updated rows. Existing Go records are retained for review.
alter table public.game_sessions
  drop constraint if exists game_sessions_game_type_check,
  add constraint game_sessions_game_type_check
    check (game_type in ('chess', 'draughts')) not valid;

alter table public.player_ratings
  drop constraint if exists player_ratings_game_type_check,
  add constraint player_ratings_game_type_check
    check (game_type in ('chess', 'draughts')) not valid;

alter table public.tournaments
  drop constraint if exists tournaments_game_type_check,
  add constraint tournaments_game_type_check
    check (game_type in ('chess', 'draughts')) not valid;

alter table public.lesson_progress
  drop constraint if exists lesson_progress_game_type_check,
  add constraint lesson_progress_game_type_check
    check (game_type in ('chess', 'draughts')) not valid;

alter table public.achievements
  drop constraint if exists achievements_game_type_check,
  add constraint achievements_game_type_check
    check (game_type is null or game_type in ('chess', 'draughts')) not valid;
