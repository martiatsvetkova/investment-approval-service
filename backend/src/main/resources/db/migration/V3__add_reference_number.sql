-- Human-readable reference number for investment applications.
-- Format: IA-<year>-<sequence>, e.g. IA-2026-0001.
-- The sequence is global and never reset per year, so numbers stay unique
-- across years and gaps are harmless.

CREATE SEQUENCE ia_reference_seq START WITH 1 INCREMENT BY 1;

-- Add the column nullable first so any existing rows can be backfilled.
ALTER TABLE investment_applications ADD COLUMN reference_number VARCHAR(50);

UPDATE investment_applications
SET reference_number = 'IA-' || to_char(created_at, 'YYYY') || '-' || lpad(nextval('ia_reference_seq')::text, 4, '0')
WHERE reference_number IS NULL;

ALTER TABLE investment_applications ALTER COLUMN reference_number SET NOT NULL;
ALTER TABLE investment_applications ADD CONSTRAINT uq_ia_reference_number UNIQUE (reference_number);
