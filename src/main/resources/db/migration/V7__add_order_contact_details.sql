-- =====================================================
-- Add Order Contact Details
-- =====================================================

ALTER TABLE public.orders

    ADD COLUMN contact_name VARCHAR(150),

    ADD COLUMN contact_email VARCHAR(254),

    ADD COLUMN contact_phone VARCHAR(20);


-- =====================================================
-- BACKFILL EXISTING DEVELOPMENT ORDERS
-- =====================================================

UPDATE public.orders
SET
    contact_name = 'Legacy Test Customer',

    contact_email = 'legacy-' || id::TEXT || '@example.com',

    contact_phone = '+910000000000'

WHERE contact_name IS NULL;


-- =====================================================
-- APPLY NOT NULL CONSTRAINTS
-- =====================================================

ALTER TABLE public.orders

    ALTER COLUMN contact_name SET NOT NULL,

    ALTER COLUMN contact_email SET NOT NULL,

    ALTER COLUMN contact_phone SET NOT NULL;


-- =====================================================
-- CHECK CONSTRAINTS
-- =====================================================

ALTER TABLE public.orders

    ADD CONSTRAINT chk_orders_contact_name
        CHECK (TRIM(contact_name) <> ''),

    ADD CONSTRAINT chk_orders_contact_email
        CHECK (TRIM(contact_email) <> ''),

    ADD CONSTRAINT chk_orders_contact_phone
        CHECK (TRIM(contact_phone) <> '');