-- Restrict client writes to user-editable fields only.
-- Friendship participants may create a request and the addressee may respond,
-- but clients cannot rewrite participant IDs or fabricate request timestamps.
REVOKE INSERT, UPDATE ON TABLE public.friendships FROM authenticated;
GRANT INSERT (requester_id, addressee_id) ON TABLE public.friendships TO authenticated;
GRANT UPDATE (status, updated_at) ON TABLE public.friendships TO authenticated;

-- A tournament participant can only register themselves for a tournament.
-- Seed and status remain controlled by trusted backend logic.
REVOKE INSERT ON TABLE public.tournament_participants FROM authenticated;
GRANT INSERT (tournament_id, player_id) ON TABLE public.tournament_participants TO authenticated;

-- Clients can create draft tournament records and edit descriptive settings.
-- Organizer identity, game type, lifecycle status, and creation timestamp are
-- not client-editable. Server-side tournament management will own lifecycle.
REVOKE INSERT, UPDATE ON TABLE public.tournaments FROM authenticated;
GRANT INSERT (
  organizer_id, name, description, game_type, variant, format,
  visibility, settings, starts_at
) ON TABLE public.tournaments TO authenticated;
GRANT UPDATE (
  name, description, variant, format, visibility, settings, starts_at, updated_at
) ON TABLE public.tournaments TO authenticated;
