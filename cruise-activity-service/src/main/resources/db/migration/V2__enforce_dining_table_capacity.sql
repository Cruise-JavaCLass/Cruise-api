DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conrelid = 'dining_tables'::regclass
          AND conname = 'chk_dining_table_capacity'
    ) THEN
        -- Existing rows can remain while new or updated rows must use supported capacities.
        ALTER TABLE dining_tables
            ADD CONSTRAINT chk_dining_table_capacity
            CHECK (capacity IN (2, 4, 8)) NOT VALID;
    END IF;
END
$$;
