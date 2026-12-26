-- Zona y tienda mínimas (las mismas filas que V3 y el fixture de La Estación) para tests sin fixture completo.
INSERT INTO zone (id, name, status) VALUES (1, 'Central', 'ACTIVE');
INSERT INTO store (id, code, name, zone_id, status, commission_threshold_pct, created_at) VALUES (1, '036', 'La Estación', 1, 'ACTIVE', NULL, '2026-12-06 00:00:00');
