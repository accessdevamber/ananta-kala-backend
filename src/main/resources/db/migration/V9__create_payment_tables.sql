-- V9: Payment management

-- 1. Overall payment status of the business order

ALTER TABLE public.orders
    ADD COLUMN payment_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID',
    ADD CONSTRAINT chk_orders_payment_status
        CHECK (payment_status IN (
            'UNPAID',
            'PAID',
            'PARTIALLY_REFUNDED',
            'REFUNDED'
        ));


-- 2. Provider orders

CREATE TABLE public.payment_orders (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    provider VARCHAR(30) NOT NULL,
    provider_order_id VARCHAR(100) NOT NULL,
    receipt VARCHAR(40) NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    amount_paid NUMERIC(12,2) NOT NULL DEFAULT 0,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_payment_orders_order_id
        UNIQUE (order_id),

-- Prevents a row in public.orders from being deleted if any row in this payment table still references its id.
-- Attempting to delete the order will immediately fail with a foreign key violation error.
    CONSTRAINT fk_payment_orders_order
        FOREIGN KEY (order_id)
        REFERENCES public.orders(id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_payment_orders_provider_order_id
        UNIQUE (provider_order_id),

    CONSTRAINT uk_payment_orders_receipt
        UNIQUE (receipt),

    CONSTRAINT chk_payment_orders_provider
        CHECK (provider IN ('RAZORPAY')),

    CONSTRAINT chk_payment_orders_status
        CHECK (status IN ('CREATED', 'ATTEMPTED', 'PAID')),

    CONSTRAINT chk_payment_orders_amount
        CHECK (amount > 0),

    CONSTRAINT chk_payment_orders_amount_paid
        CHECK (amount_paid BETWEEN 0 AND amount),

    CONSTRAINT chk_payment_orders_currency
        CHECK (currency = 'INR'),

    CONSTRAINT chk_payment_orders_provider_id
        CHECK (TRIM(provider_order_id) <> ''),

    CONSTRAINT chk_payment_orders_receipt
        CHECK (TRIM(receipt) <> '')
);


-- 3. Individual payment attempts

CREATE TABLE public.payments (
    id UUID PRIMARY KEY,
    payment_order_id UUID NOT NULL,
    provider_payment_id VARCHAR(100) NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    method VARCHAR(30),
    status VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    amount_refunded NUMERIC(12,2) NOT NULL DEFAULT 0,
    fee NUMERIC(12,2),
    tax NUMERIC(12,2),
    error_code VARCHAR(100),
    error_description TEXT,
    captured_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_payments_payment_order
        FOREIGN KEY (payment_order_id)
        REFERENCES public.payment_orders(id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_payments_provider_payment_id
        UNIQUE (provider_payment_id),

    CONSTRAINT chk_payments_provider_id
        CHECK (TRIM(provider_payment_id) <> ''),

    CONSTRAINT chk_payments_amount
        CHECK (amount > 0),

    CONSTRAINT chk_payments_currency
        CHECK (currency = 'INR'),

    CONSTRAINT chk_payments_status
        CHECK (status IN (
            'CREATED',
            'AUTHORIZED',
            'CAPTURED',
            'FAILED',
            'REFUNDED'
        )),

    CONSTRAINT chk_payments_method
        CHECK (method IN (
            'UPI',
            'CARD',
            'NETBANKING',
            'WALLET',
            'EMI',
            'PAYLATER',
            'OTHER'
        )),

    CONSTRAINT chk_payments_amount_refunded
        CHECK (amount_refunded BETWEEN 0 AND amount),

    CONSTRAINT chk_payments_fee
        CHECK (fee >= 0),

    CONSTRAINT chk_payments_tax
        CHECK (tax >= 0)
);

CREATE INDEX idx_payments_payment_order_id
    ON public.payments(payment_order_id);