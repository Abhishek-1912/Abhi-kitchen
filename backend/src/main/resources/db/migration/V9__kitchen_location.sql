-- The delivery radius is measured from the kitchen (PRD 5.5, 16.1).
ALTER TABLE kitchen_settings ADD COLUMN kitchen_latitude NUMERIC(9,6) NOT NULL
    CHECK (kitchen_latitude BETWEEN -90 AND 90);
ALTER TABLE kitchen_settings ADD COLUMN kitchen_longitude NUMERIC(9,6) NOT NULL
    CHECK (kitchen_longitude BETWEEN -180 AND 180);
