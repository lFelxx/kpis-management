/** Tienda visible para el usuario (GET /api/stores). */
export interface Store {
  id: number;
  code: string;
  name: string;
  zoneId?: number;
  zoneName?: string;
  /** Ubicación para el mapa; sin ella la tienda solo sale en la lista. */
  latitude?: number | null;
  longitude?: number | null;
}
