CREATE TABLE public.user_addresses (

    id UUID PRIMARY KEY,

    user_id UUID NOT NULL,

    recipient_name VARCHAR(150) NOT NULL,

    recipient_phone VARCHAR(20) NOT NULL,

    address_line1 VARCHAR(255) NOT NULL,

    address_line2 VARCHAR(255),

    city VARCHAR(100) NOT NULL,

    state VARCHAR(100) NOT NULL,

    postal_code VARCHAR(20) NOT NULL,

    country VARCHAR(2) NOT NULL DEFAULT 'IN',

    label VARCHAR(50),

    is_default BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_user_addresses_user
        FOREIGN KEY (user_id)
        REFERENCES public.users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_user_addresses_recipient_name
        CHECK (TRIM(recipient_name) <> ''),

    CONSTRAINT chk_user_addresses_recipient_phone
        CHECK (TRIM(recipient_phone) <> ''),

    CONSTRAINT chk_user_addresses_line1
        CHECK (TRIM(address_line1) <> ''),

    CONSTRAINT chk_user_addresses_city
        CHECK (TRIM(city) <> ''),

    CONSTRAINT chk_user_addresses_state
        CHECK (TRIM(state) <> ''),

    CONSTRAINT chk_user_addresses_postal_code
        CHECK (TRIM(postal_code) <> ''),

    CONSTRAINT chk_user_addresses_country
        CHECK (country ~ '^[A-Z]{2}$')
);


-- Index for fetching all addresses of a User

CREATE INDEX idx_user_addresses_user_id
    ON public.user_addresses(user_id);


-- Maximum one default address per User

CREATE UNIQUE INDEX uk_user_addresses_default
    ON public.user_addresses(user_id)
    WHERE is_default = TRUE;