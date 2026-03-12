CREATE TABLE user_places
(
    place_id UUID NOT NULL,
    user_id  UUID NOT NULL,
    CONSTRAINT pk_user_places PRIMARY KEY (place_id, user_id)
);

ALTER TABLE user_places
    ADD CONSTRAINT fk_usepla_on_place FOREIGN KEY (place_id) REFERENCES places (id) on delete cascade;

ALTER TABLE user_places
    ADD CONSTRAINT fk_usepla_on_user FOREIGN KEY (user_id) REFERENCES users (id) on delete cascade;

ALTER TABLE places
    DROP COLUMN author_id CASCADE;

ALTER TABLE places
    ADD COLUMN is_default BOOLEAN DEFAULT FALSE;