-- Removes tables and columns that belonged to API-only features the mobile app
-- now keeps on-device (places, contacts, medications, SOS alerts, activity log)
-- or that are no longer used (FCM tokens, guardian mode). Safe to run on existing databases.
DROP TABLE IF EXISTS places;
DROP TABLE IF EXISTS contacts;
DROP TABLE IF EXISTS medications;
DROP TABLE IF EXISTS sos_alerts;
DROP TABLE IF EXISTS activity_log;
ALTER TABLE users DROP COLUMN IF EXISTS fcm_token;
ALTER TABLE users DROP COLUMN IF EXISTS guardian_mode;
