ALTER TABLE users
    ADD COLUMN phone VARCHAR(10),
    ADD COLUMN whatsapp VARCHAR(10);

ALTER TABLE users
    ADD CONSTRAINT chk_users_phone
        CHECK (phone IS NULL OR phone ~ '^3[0-9]{9}$'),
    ADD CONSTRAINT chk_users_whatsapp
        CHECK (whatsapp IS NULL OR whatsapp ~ '^3[0-9]{9}$');
