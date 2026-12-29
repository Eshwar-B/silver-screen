-- V5__add_image_fields.sql
ALTER TABLE movies 
    ADD COLUMN banner_url VARCHAR(500) DEFAULT '' COMMENT 'Optional banner image URL',
    ADD COLUMN thumbnail_url VARCHAR(500) DEFAULT '' COMMENT 'Optional thumbnail image URL',
    ADD COLUMN rating DECIMAL(3,1) NULL COMMENT 'Rating (0-10)',
    ADD COLUMN trailer_url VARCHAR(500) NULL COMMENT 'Trailer URL',
    ADD COLUMN status VARCHAR(30) NULL COMMENT 'Movie status';
