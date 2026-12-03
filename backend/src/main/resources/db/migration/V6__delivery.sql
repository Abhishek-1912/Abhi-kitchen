CREATE TABLE delivery_partners (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE REFERENCES users(id),
    vehicle_type VARCHAR(30) NOT NULL,
    vehicle_number VARCHAR(20),
    approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (approval_status IN ('PENDING', 'APPROVED', 'DECLINED')),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    availability_status VARCHAR(10) NOT NULL DEFAULT 'OFFLINE' CHECK (availability_status IN ('ONLINE', 'OFFLINE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE delivery_providers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider_name VARCHAR(80) NOT NULL UNIQUE,
    configuration JSONB NOT NULL DEFAULT '{}',
    active BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE delivery_assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(id),
    partner_id UUID REFERENCES delivery_partners(id),
    provider_id UUID REFERENCES delivery_providers(id),
    status VARCHAR(20) NOT NULL CHECK (status IN ('REQUESTED', 'ACCEPTED', 'PICKED_UP', 'OUT_FOR_DELIVERY', 'DELIVERED', 'REJECTED', 'CANCELLED', 'FAILED')),
    external_reference VARCHAR(150),
    tracking_url VARCHAR(500),
    quoted_fee NUMERIC(10,2) CHECK (quoted_fee >= 0),
    partner_earning NUMERIC(10,2) CHECK (partner_earning >= 0),
    reject_reason VARCHAR(500),
    accepted_at TIMESTAMPTZ,
    picked_up_at TIMESTAMPTZ,
    delivered_at TIMESTAMPTZ,
    CONSTRAINT ck_assignment_carrier CHECK (num_nonnulls(partner_id, provider_id) = 1),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_assignments_order ON delivery_assignments (order_id);
CREATE INDEX idx_assignments_partner ON delivery_assignments (partner_id, created_at DESC);
-- One live assignment per order, and one active delivery per own partner (D19). An unanswered request does not count against the partner.
CREATE UNIQUE INDEX uq_assignment_live_order ON delivery_assignments (order_id) WHERE status NOT IN ('REJECTED','CANCELLED','FAILED');
CREATE UNIQUE INDEX uq_assignment_active_partner ON delivery_assignments (partner_id) WHERE status IN ('ACCEPTED','PICKED_UP','OUT_FOR_DELIVERY');

CREATE TABLE delivery_locations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    assignment_id UUID NOT NULL REFERENCES delivery_assignments(id),
    latitude NUMERIC(9,6) NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude NUMERIC(9,6) NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    accuracy NUMERIC(8,2),
    heading NUMERIC(5,2),
    recorded_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_locations_assignment ON delivery_locations (assignment_id, recorded_at DESC);

CREATE TABLE delivery_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    assignment_id UUID NOT NULL REFERENCES delivery_assignments(id),
    event_type VARCHAR(60) NOT NULL,
    external_reference VARCHAR(150) UNIQUE,
    payload JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_delivery_events_assignment ON delivery_events (assignment_id, created_at);
