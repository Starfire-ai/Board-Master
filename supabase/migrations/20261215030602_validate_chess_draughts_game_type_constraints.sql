-- Validate the two-game constraints after checking existing data.
alter table public.game_sessions validate constraint game_sessions_game_type_check;
alter table public.player_ratings validate constraint player_ratings_game_type_check;
alter table public.tournaments validate constraint tournaments_game_type_check;
alter table public.lesson_progress validate constraint lesson_progress_game_type_check;
alter table public.achievements validate constraint achievements_game_type_check;
