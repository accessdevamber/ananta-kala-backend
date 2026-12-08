-- =====================================================
-- USERS
-- =====================================================

CREATE TABLE public.users (

    id UUID PRIMARY KEY,

    first_name VARCHAR(100) NOT NULL,

    last_name VARCHAR(100),

    email VARCHAR(254) NOT NULL,

    phone VARCHAR(20),

    password_hash VARCHAR(255) NOT NULL,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT chk_users_first_name
        CHECK (TRIM(first_name) <> ''),

    CONSTRAINT chk_users_email
        CHECK (TRIM(email) <> ''),

    CONSTRAINT chk_users_password_hash
        CHECK (TRIM(password_hash) <> ''),

    CONSTRAINT chk_users_phone
        CHECK (
            phone IS NULL
            OR TRIM(phone) <> ''
        )
);


-- =====================================================
-- ROLES
-- =====================================================

CREATE TABLE public.roles (

    id UUID PRIMARY KEY,

    name VARCHAR(30) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uk_roles_name
        UNIQUE (name),

    CONSTRAINT chk_roles_name
        CHECK (
            name IN ('CUSTOMER', 'ADMIN')
        )
);


-- =====================================================
-- USER ROLES
-- =====================================================

CREATE TABLE public.user_roles (

    user_id UUID NOT NULL,

    role_id UUID NOT NULL,

    CONSTRAINT pk_user_roles
        PRIMARY KEY (user_id, role_id),

    CONSTRAINT fk_user_roles_user
        FOREIGN KEY (user_id)
        REFERENCES public.users(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_user_roles_role
        FOREIGN KEY (role_id)
        REFERENCES public.roles(id)
        ON DELETE RESTRICT
);


-- =====================================================
-- INDEXES
-- =====================================================

CREATE UNIQUE INDEX uk_users_email
    ON public.users (LOWER(email));

CREATE INDEX idx_user_roles_role_id
    ON public.user_roles(role_id);


-- =====================================================
-- SEED ROLES
-- =====================================================

INSERT INTO public.roles (
    id,
    name,
    created_at,
    updated_at
)
VALUES
(
    '00000000-0000-4000-8000-000000000001',
    'CUSTOMER',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
),
(
    '00000000-0000-4000-8000-000000000002',
    'ADMIN',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);