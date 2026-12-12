BEGIN;

CREATE SCHEMA IF NOT EXISTS users;
CREATE SCHEMA IF NOT EXISTS requests;
CREATE SCHEMA IF NOT EXISTS comments;

DO $$
DECLARE
    foreign_key record;
BEGIN
    IF to_regclass('public.users') IS NULL THEN
        RETURN;
    END IF;

    ALTER TABLE public.events ADD COLUMN initiator_name varchar(250);
    UPDATE public.events e SET initiator_name = u.name FROM public.users u WHERE e.initiator_id = u.id;
    ALTER TABLE public.events ALTER COLUMN initiator_name SET NOT NULL;

    ALTER TABLE public.comments ADD COLUMN author_name varchar(250);
    UPDATE public.comments c SET author_name = u.name FROM public.users u WHERE c.author_id = u.id;
    ALTER TABLE public.comments ALTER COLUMN author_name SET NOT NULL;

    FOR foreign_key IN
        SELECT conrelid::regclass AS relation, conname
        FROM pg_constraint
        WHERE contype = 'f' AND (
            (conrelid = 'public.events'::regclass AND confrelid = 'public.users'::regclass)
            OR (conrelid IN ('public.comments'::regclass, 'public.participation_requests'::regclass)
                AND confrelid IN ('public.users'::regclass, 'public.events'::regclass))
        )
    LOOP
        EXECUTE format('ALTER TABLE %s DROP CONSTRAINT %I', foreign_key.relation, foreign_key.conname);
    END LOOP;

    ALTER TABLE public.users SET SCHEMA users;
    ALTER TABLE public.participation_requests SET SCHEMA requests;
    ALTER TABLE public.comments SET SCHEMA comments;
END
$$;

COMMIT;
