-- Contraseña temporal (alta por un admin o reset): el usuario debe cambiarla antes de usar la app.
-- Los usuarios existentes no quedan obligados.
ALTER TABLE users ADD COLUMN must_change_password bit(1) NOT NULL DEFAULT b'0';
