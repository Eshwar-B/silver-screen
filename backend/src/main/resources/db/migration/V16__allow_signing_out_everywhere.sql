-- A login only works while it carries this number. Raising it ends every login of that user.
ALTER TABLE users ADD COLUMN token_version INT NOT NULL DEFAULT 0;
