-- Limpieza previa al multitenant: duplicados, uniques que faltaban y tabla huérfana.

-- Conserva el registro de MAX(id) por (adviser_id, year, month).
DELETE g FROM monthly_goal g
JOIN monthly_goal k ON k.adviser_id = g.adviser_id AND k.year = g.year AND k.month = g.month AND k.id > g.id;

DELETE s FROM monthly_summary s
JOIN monthly_summary k ON k.adviser_id = s.adviser_id AND k.year = s.year AND k.month = s.month AND k.id > s.id;

ALTER TABLE monthly_goal ADD CONSTRAINT uk_monthly_goal_adviser_year_month UNIQUE (adviser_id, year, month);
ALTER TABLE monthly_summary ADD CONSTRAINT uk_monthly_summary_adviser_year_month UNIQUE (adviser_id, year, month);

-- La entidad StoreMetrics se eliminó; sales NO lleva unique (varias ventas manuales el mismo día son válidas).
DROP TABLE store_metrics;

-- La entidad Adviser mapea rest_day como Integer; en producción quedó tinyint(1) (JDBC lo ve como BIT).
ALTER TABLE advisers MODIFY rest_day INT NULL;
