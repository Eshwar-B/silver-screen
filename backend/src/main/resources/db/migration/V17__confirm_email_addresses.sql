-- Tickets are only emailed to addresses whose owner opened the link sent there
ALTER TABLE users ADD COLUMN email_confirmed BOOLEAN NOT NULL DEFAULT FALSE;
