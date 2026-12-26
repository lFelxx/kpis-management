-- Ubicación de la tienda para el mapa de "Mis tiendas". Opcional: sin coordenadas la tienda solo sale en la lista.
ALTER TABLE store ADD COLUMN latitude DOUBLE NULL, ADD COLUMN longitude DOUBLE NULL;
