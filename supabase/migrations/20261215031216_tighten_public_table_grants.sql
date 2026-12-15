-- Guests use BoardMaster locally; anonymous Auth sessions must not access cloud tables.
REVOKE ALL PRIVILEGES ON ALL TABLES IN SCHEMA public FROM anon;

-- Start authenticated clients with read-only access. RLS remains the row-level boundary.
REVOKE ALL PRIVILEGES ON ALL TABLES IN SCHEMA public FROM authenticated;
GRANT SELECT ON ALL TABLES IN SCHEMA public TO authenticated;

-- Only allow writes for tables with explicit user-scoped RLS policies.
GRANT INSERT, UPDATE ON TABLE public.profiles TO authenticated;
GRANT INSERT, UPDATE ON TABLE public.friendships TO authenticated;
GRANT INSERT, UPDATE ON TABLE public.tournaments TO authenticated;
GRANT INSERT ON TABLE public.tournament_participants TO authenticated;
GRANT INSERT, UPDATE ON TABLE public.lesson_progress TO authenticated;

-- Cloud game state, moves, ratings, and awarded achievements remain server-managed.
-- service_role privileges are intentionally unchanged for trusted backend processing.
