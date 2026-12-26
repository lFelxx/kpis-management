import { User } from './User';

const zoneLabel = (zone: string) => (/^zona\b/i.test(zone) ? zone : `Zona ${zone}`);

/** Zona del usuario en una línea: "Zona Central" o "3 zonas". Nada si no tiene zona (ve todas las tiendas). */
export function accessScope(user: User | null): string | null {
  const zones = user?.zoneNames ?? [];
  if (zones.length === 1) return zoneLabel(zones[0]);
  if (zones.length > 1) return `${zones.length} zonas`;
  return null;
}
