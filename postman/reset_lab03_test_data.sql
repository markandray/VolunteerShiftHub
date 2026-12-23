\set ON_ERROR_STOP on

BEGIN;

DO $guard$
BEGIN
    IF current_database() <> 'volunteershifthub_postman' THEN
        RAISE EXCEPTION
            'Safety guard: refusing to reset database %',
            current_database();
    END IF;
END
$guard$;

LOCK TABLE
    organizer_profiles,
    organizer_causes,
    volunteer_shifts,
    volunteer_shift_tags
IN ACCESS EXCLUSIVE MODE;

DO $guard$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM organizer_profiles
        WHERE email IS NULL
           OR email !~ '^lab03-[abc]-[a-z0-9]+-[a-z0-9]+@example[.]test$'
    ) THEN
        RAISE EXCEPTION
            'Safety guard: unexpected organizer records found';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM volunteer_shifts s
        LEFT JOIN organizer_profiles p
            ON p.id = s.owner_id
        WHERE p.id IS NULL
           OR p.email IS NULL
           OR p.email !~ '^lab03-[abc]-[a-z0-9]+-[a-z0-9]+@example[.]test$'
    ) THEN
        RAISE EXCEPTION
            'Safety guard: unexpected shift records found';
    END IF;
END
$guard$;

DELETE FROM volunteer_shift_tags;
DELETE FROM volunteer_shifts;
DELETE FROM organizer_causes;
DELETE FROM organizer_profiles;

DO $verify$
BEGIN
    IF EXISTS (SELECT 1 FROM organizer_profiles)
       OR EXISTS (SELECT 1 FROM organizer_causes)
       OR EXISTS (SELECT 1 FROM volunteer_shifts)
       OR EXISTS (SELECT 1 FROM volunteer_shift_tags)
    THEN
        RAISE EXCEPTION
            'Reset verification failed';
    END IF;
END
$verify$;

COMMIT;

SELECT current_database() AS reset_database;

SELECT 'organizer_profiles' AS table_name,
       COUNT(*) AS record_count
FROM organizer_profiles
UNION ALL
SELECT 'organizer_causes', COUNT(*)
FROM organizer_causes
UNION ALL
SELECT 'volunteer_shifts', COUNT(*)
FROM volunteer_shifts
UNION ALL
SELECT 'volunteer_shift_tags', COUNT(*)
FROM volunteer_shift_tags;
