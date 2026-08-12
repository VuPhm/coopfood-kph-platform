-- F1 baseline: establishes Flyway history before any domain schema is introduced.
-- Domain tables require their own immutable migration in a later vertical slice.
SELECT 1;
