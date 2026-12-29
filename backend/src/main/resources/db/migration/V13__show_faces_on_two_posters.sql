-- The old pictures for these two movies did not show the actor's face.
-- The Maharshi picture is wide; the website crops it to poster shape around the middle, where he stands.

UPDATE movies SET poster_url = 'https://images.metahub.space/poster/small/tt9389998/img' WHERE title = 'Pushpa: The Rise';
UPDATE movies SET poster_url = 'https://images.metahub.space/background/medium/tt8333978/img' WHERE title = 'Maharshi';
