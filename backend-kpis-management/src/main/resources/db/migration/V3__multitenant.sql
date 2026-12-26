-- Multitenant (spec §5.3): empresa → zonas → tiendas. Todo lo existente queda en La Estación (zona Central).

CREATE TABLE zone (
  id bigint NOT NULL AUTO_INCREMENT,
  name varchar(255) NOT NULL,
  status varchar(20) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_zone_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- code = CODIGO_DE_SUCURSAL del CSV del POS (§10.2).
CREATE TABLE store (
  id bigint NOT NULL AUTO_INCREMENT,
  code varchar(20) NOT NULL,
  name varchar(255) NOT NULL,
  zone_id bigint NOT NULL,
  status varchar(20) NOT NULL,
  commission_threshold_pct double DEFAULT NULL,
  created_at datetime(6) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_store_code UNIQUE (code),
  CONSTRAINT uk_store_name UNIQUE (name),
  CONSTRAINT fk_store_zone FOREIGN KEY (zone_id) REFERENCES zone (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE user_zone (
  user_id bigint NOT NULL,
  zone_id bigint NOT NULL,
  PRIMARY KEY (user_id, zone_id),
  CONSTRAINT fk_user_zone_user FOREIGN KEY (user_id) REFERENCES users (id),
  CONSTRAINT fk_user_zone_zone FOREIGN KEY (zone_id) REFERENCES zone (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE app_config (
  config_key varchar(100) NOT NULL,
  config_value varchar(255) NOT NULL,
  PRIMARY KEY (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO app_config (config_key, config_value) VALUES ('commission.base_pct', '1.2'), ('commission.threshold_pct', '80');

INSERT INTO zone (name, status) VALUES ('Central', 'ACTIVE');
INSERT INTO store (code, name, zone_id, status, created_at)
SELECT '036', 'La Estación', id, 'ACTIVE', NOW(6) FROM zone WHERE name = 'Central';

-- Asesores: tienda + active → status (NULL contaba como inactivo, igual que `a.active = true`).
ALTER TABLE advisers ADD COLUMN store_id bigint NULL, ADD COLUMN status varchar(20) NULL;
UPDATE advisers SET store_id = (SELECT id FROM store WHERE code = '036'),
                    status = IF(active = b'1', 'ACTIVE', 'INACTIVE');
ALTER TABLE advisers MODIFY store_id bigint NOT NULL, MODIFY status varchar(20) NOT NULL, DROP COLUMN active,
  ADD CONSTRAINT fk_advisers_store FOREIGN KEY (store_id) REFERENCES store (id);

-- Tablas por periodo o configuración: store_id y uniques por tienda (§5.2).
ALTER TABLE budget_template ADD COLUMN store_id bigint NULL;
UPDATE budget_template SET store_id = (SELECT id FROM store WHERE code = '036');
ALTER TABLE budget_template MODIFY store_id bigint NOT NULL,
  ADD CONSTRAINT fk_budget_template_store FOREIGN KEY (store_id) REFERENCES store (id),
  ADD CONSTRAINT uk_budget_template_store_year_month UNIQUE (store_id, year, month),
  DROP INDEX UKjc06d59bknh6qxvryypcbn399;

ALTER TABLE weekly_top_product ADD COLUMN store_id bigint NULL;
UPDATE weekly_top_product SET store_id = (SELECT id FROM store WHERE code = '036');
ALTER TABLE weekly_top_product MODIFY store_id bigint NOT NULL,
  ADD CONSTRAINT fk_weekly_top_product_store FOREIGN KEY (store_id) REFERENCES store (id),
  ADD CONSTRAINT uk_weekly_top_product_store_year_week UNIQUE (store_id, year, week_number),
  DROP INDEX UKoh0tcxewpakunbdoqg4hksq82;

ALTER TABLE weekly_schedule ADD COLUMN store_id bigint NULL;
UPDATE weekly_schedule SET store_id = (SELECT id FROM store WHERE code = '036');
ALTER TABLE weekly_schedule MODIFY store_id bigint NOT NULL,
  ADD CONSTRAINT fk_weekly_schedule_store FOREIGN KEY (store_id) REFERENCES store (id),
  ADD CONSTRAINT uk_weekly_schedule_store_week UNIQUE (store_id, week_start),
  DROP INDEX UKfw7kekwcx9u0axygbc6qcbnq;

-- Una configuración de horarios por tienda.
ALTER TABLE schedule_config ADD COLUMN store_id bigint NULL;
UPDATE schedule_config SET store_id = (SELECT id FROM store WHERE code = '036');
ALTER TABLE schedule_config MODIFY store_id bigint NOT NULL,
  ADD CONSTRAINT fk_schedule_config_store FOREIGN KEY (store_id) REFERENCES store (id),
  ADD CONSTRAINT uk_schedule_config_store UNIQUE (store_id);

-- generation_rules obtiene la tienda a través de shift_templates.
ALTER TABLE shift_templates ADD COLUMN store_id bigint NULL;
UPDATE shift_templates SET store_id = (SELECT id FROM store WHERE code = '036');
ALTER TABLE shift_templates MODIFY store_id bigint NOT NULL,
  ADD CONSTRAINT fk_shift_templates_store FOREIGN KEY (store_id) REFERENCES store (id);

-- Usuarios (§6.3): el admin de la app pasa a PLATFORM_ADMIN; el resto, a STORE_ADMIN de La Estación.
ALTER TABLE users ADD COLUMN role varchar(30) NULL, ADD COLUMN store_id bigint NULL, ADD COLUMN adviser_id bigint NULL;
UPDATE users SET role = 'PLATFORM_ADMIN' WHERE username = '${adminuser}';
UPDATE users SET role = 'STORE_ADMIN', store_id = (SELECT id FROM store WHERE code = '036')
WHERE username <> '${adminuser}';
ALTER TABLE users MODIFY role varchar(30) NOT NULL,
  ADD CONSTRAINT fk_users_store FOREIGN KEY (store_id) REFERENCES store (id),
  ADD CONSTRAINT fk_users_adviser FOREIGN KEY (adviser_id) REFERENCES advisers (id);

DROP TABLE user_roles;
DROP TABLE roles;
