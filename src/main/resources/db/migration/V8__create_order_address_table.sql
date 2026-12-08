CREATE TABLE public.order_addresses (

    id UUID PRIMARY KEY,

    order_id UUID NOT NULL,

    recipient_name VARCHAR(150) NOT NULL,

    recipient_phone VARCHAR(20) NOT NULL,

    address_line1 VARCHAR(255) NOT NULL,

    address_line2 VARCHAR(255),

    city VARCHAR(100) NOT NULL,

    state VARCHAR(100) NOT NULL,

    postal_code VARCHAR(20) NOT NULL,

    country VARCHAR(2) NOT NULL DEFAULT 'IN',

    created_at TIMESTAMPTZ NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uk_order_addresses_order_id
        UNIQUE (order_id),

    CONSTRAINT fk_order_addresses_order
        FOREIGN KEY (order_id)
        REFERENCES public.orders(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_order_addresses_recipient_name
        CHECK (TRIM(recipient_name) <> ''),

    CONSTRAINT chk_order_addresses_recipient_phone
        CHECK (TRIM(recipient_phone) <> ''),

    CONSTRAINT chk_order_addresses_line1
        CHECK (TRIM(address_line1) <> ''),

    CONSTRAINT chk_order_addresses_city
        CHECK (TRIM(city) <> ''),

    CONSTRAINT chk_order_addresses_state
        CHECK (TRIM(state) <> ''),

    CONSTRAINT chk_order_addresses_postal_code
        CHECK (TRIM(postal_code) <> ''),

    CONSTRAINT chk_order_addresses_country
        CHECK (country ~ '^[A-Z]{2}$')
);


-- =====================================================
-- BACKFILL EXISTING PHYSICAL DEVELOPMENT ORDERS
-- =====================================================

INSERT INTO public.order_addresses (

    id,
    order_id,
    recipient_name,
    recipient_phone,
    address_line1,
    address_line2,
    city,
    state,
    postal_code,
    country,
    created_at,
    updated_at

)

SELECT

    gen_random_uuid(),
    o.id,
    o.contact_name,
    o.contact_phone,
    'Legacy Test Address - Not for Delivery',
    NULL,
    'Bengaluru',
    'Karnataka',
    '560001',
    'IN',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP

FROM public.orders o

WHERE EXISTS (

    SELECT 1
    FROM public.order_items oi
    WHERE oi.order_id = o.id
      AND oi.product_type = 'FRAMED_CANVAS'

);