-- RAFIQ Marketplace: assistant profiles, bookings, booking events, reviews
-- Idempotent so it can be applied to existing databases safely.

ALTER TABLE users ADD COLUMN IF NOT EXISTS role VARCHAR(20) NOT NULL DEFAULT 'user';

-- Assistants: a user with role 'assistant' owns one profile that an admin must approve.
CREATE TABLE IF NOT EXISTS assistant_profiles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    display_name VARCHAR(100) NOT NULL,
    specialization VARCHAR(120) NOT NULL DEFAULT '',
    bio TEXT NOT NULL DEFAULT '',
    skills TEXT[] NOT NULL DEFAULT '{}',
    hourly_price NUMERIC(10,2) NOT NULL CHECK (hourly_price >= 0),
    city VARCHAR(100) NOT NULL DEFAULT 'Cairo',
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    service_radius_km DOUBLE PRECISION NOT NULL DEFAULT 25,
    status VARCHAR(20) NOT NULL DEFAULT 'pending'
        CHECK (status IN ('pending', 'approved', 'rejected', 'suspended')),
    verified BOOLEAN NOT NULL DEFAULT false,
    available BOOLEAN NOT NULL DEFAULT true,
    rating_avg NUMERIC(3,2) NOT NULL DEFAULT 0,
    rating_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Bookings: state machine requested -> accepted -> in_progress -> completed
-- (requested -> declined/cancelled, accepted -> cancelled).
CREATE TABLE IF NOT EXISTS bookings (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    reference VARCHAR(32) UNIQUE NOT NULL,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    assistant_id UUID NOT NULL REFERENCES assistant_profiles(id) ON DELETE RESTRICT,
    needs TEXT[] NOT NULL DEFAULT '{}',
    from_location VARCHAR(255) NOT NULL,
    to_location VARCHAR(255) NOT NULL,
    preferred_date VARCHAR(10) NOT NULL DEFAULT '',
    preferred_time VARCHAR(5) NOT NULL DEFAULT '',
    is_recurring BOOLEAN NOT NULL DEFAULT false,
    distance_km NUMERIC(8,2) NOT NULL DEFAULT 0,
    estimated_hours NUMERIC(5,2) NOT NULL,
    hourly_rate NUMERIC(10,2) NOT NULL,
    total_amount NUMERIC(10,2) NOT NULL,
    commission_rate NUMERIC(4,3) NOT NULL DEFAULT 0.150,
    platform_fee NUMERIC(10,2) NOT NULL,
    assistant_payout NUMERIC(10,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'requested'
        CHECK (status IN ('requested', 'accepted', 'in_progress', 'completed', 'declined', 'cancelled')),
    notes TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    accepted_at TIMESTAMPTZ,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    cancelled_by UUID
);

-- Audit trail for every booking action (status changes, ratings, cancellation reasons).
CREATE TABLE IF NOT EXISTS booking_events (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    event_type VARCHAR(30) NOT NULL,
    actor_id UUID REFERENCES users(id) ON DELETE SET NULL,
    note TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- One review per completed booking; aggregated onto assistant_profiles.rating_avg/rating_count.
CREATE TABLE IF NOT EXISTS reviews (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    booking_id UUID NOT NULL UNIQUE REFERENCES bookings(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    assistant_id UUID NOT NULL REFERENCES assistant_profiles(id) ON DELETE CASCADE,
    rating SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_assistant_profiles_status ON assistant_profiles(status);
CREATE INDEX IF NOT EXISTS idx_assistant_profiles_user_id ON assistant_profiles(user_id);
CREATE INDEX IF NOT EXISTS idx_bookings_user_id ON bookings(user_id);
CREATE INDEX IF NOT EXISTS idx_bookings_assistant_id ON bookings(assistant_id);
CREATE INDEX IF NOT EXISTS idx_bookings_status ON bookings(status);
CREATE INDEX IF NOT EXISTS idx_booking_events_booking_id ON booking_events(booking_id);
CREATE INDEX IF NOT EXISTS idx_reviews_assistant_id ON reviews(assistant_id);
