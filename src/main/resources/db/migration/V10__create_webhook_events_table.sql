CREATE TABLE public.webhook_events (

    id UUID PRIMARY KEY,

    provider VARCHAR(30) NOT NULL,

    provider_event_id VARCHAR(150) NOT NULL,

    event_type VARCHAR(100) NOT NULL,

    provider_order_id VARCHAR(100),

    provider_payment_id VARCHAR(100),

    payload_hash CHAR(64) NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',

    received_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    processed_at TIMESTAMPTZ,

    CONSTRAINT uk_webhook_events_provider_event_id
        UNIQUE (provider, provider_event_id),

    CONSTRAINT chk_webhook_events_provider
        CHECK (provider IN ('RAZORPAY')),

    CONSTRAINT chk_webhook_events_status
        CHECK (status IN (
            'RECEIVED',
            'PROCESSED',
            'IGNORED'
        )),

    CONSTRAINT chk_webhook_events_event_id
        CHECK (TRIM(provider_event_id) <> ''),

    CONSTRAINT chk_webhook_events_event_type
        CHECK (TRIM(event_type) <> ''),

    CONSTRAINT chk_webhook_events_payload_hash
        CHECK (payload_hash ~ '^[a-f0-9]{64}$'),

    CONSTRAINT chk_webhook_events_processed_at
        CHECK (
            (status = 'RECEIVED' AND processed_at IS NULL)
            OR
            (status IN ('PROCESSED', 'IGNORED')
                AND processed_at IS NOT NULL)
        )
);

CREATE INDEX idx_webhook_events_provider_order_id
    ON public.webhook_events(provider_order_id);

CREATE INDEX idx_webhook_events_provider_payment_id
    ON public.webhook_events(provider_payment_id);