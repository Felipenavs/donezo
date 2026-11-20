CREATE TABLE app_user(
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL
);

CREATE UNIQUE INDEX app_user_username_unique_lower_key ON app_user (lower(username));
CREATE UNIQUE INDEX app_user_email_unique_lower_key ON app_user (lower(email));



CREATE TABLE place(
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    invite_code VARCHAR(8) NOT NULL
);

CREATE UNIQUE INDEX place_invite_code_unique_key ON place (invite_code);


CREATE TABLE membership(
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role VARCHAR(25) NOT NULL,
    user_id UUID NOT NULL,
    place_id UUID NOT NULL,
    CONSTRAINT membership_user_id_fk FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE CASCADE,
    CONSTRAINT membership_place_id_fk FOREIGN KEY (place_id) REFERENCES place(id) ON DELETE CASCADE,
    CONSTRAINT membership_unique_user_place UNIQUE(user_id, place_id)
);

CREATE INDEX membership_place_id_idx ON membership(place_id);


CREATE TABLE task(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(25) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    place_id UUID NOT NULL,
    created_by UUID,
    assigned_to UUID,
    CONSTRAINT task_place_id_fk FOREIGN KEY(place_id) REFERENCES place(id) ON DELETE CASCADE,
    CONSTRAINT task_created_by_fk FOREIGN KEY (created_by) REFERENCES app_user(id) ON DELETE SET NULL,
    CONSTRAINT task_assigned_to_fk FOREIGN KEY (assigned_to) REFERENCES app_user(id) ON DELETE SET NULL
);

CREATE INDEX task_assigned_to_idx ON task(assigned_to);
CREATE INDEX task_place_id_idx ON task(place_id);
CREATE INDEX task_created_by_idx ON task(created_by);





