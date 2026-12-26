export type EntityStatus = 'ACTIVE' | 'INACTIVE';

export interface Zone { id: number; name: string; status: EntityStatus; }
export interface ZoneInput { name: string; status?: EntityStatus | null; }

export interface AdminStore {
  id: number;
  code: string;
  name: string;
  zoneId: number | null;
  zoneName?: string | null;
  status: EntityStatus;
  commissionThresholdPct: number | null;
  latitude: number | null;
  longitude: number | null;
}
export interface StoreInput {
  code: string;
  name: string;
  zoneId: number | null;
  status?: EntityStatus | null;
  commissionThresholdPct: number | null;
  /** Obligatorias en el tipo: el backend borra la ubicación si no se envían. */
  latitude: number | null;
  longitude: number | null;
}

export interface Coordinates { latitude: number | null; longitude: number | null; }

/** "4.6097, -74.0817" (como lo copia Google Maps) → coordenadas; vacío → sin ubicación; null si no es válido. */
export function parseCoordinates(text: string): Coordinates | null {
  if (!text.trim()) return { latitude: null, longitude: null };
  const parts = text.split(',').map((p) => Number(p.trim()));
  if (parts.length !== 2 || parts.some((n) => Number.isNaN(n))) return null;
  const [latitude, longitude] = parts;
  if (Math.abs(latitude) > 90 || Math.abs(longitude) > 180) return null;
  return { latitude, longitude };
}

export const formatCoordinates = (s: Coordinates) =>
  s.latitude == null || s.longitude == null ? '' : `${s.latitude}, ${s.longitude}`;

import type { Role } from '../auth/roles';
export { ROLES, type Role } from '../auth/roles';

export interface AdminUser {
  id: number;
  username: string;
  email: string;
  active: boolean;
  role: Role;
  storeId: number | null;
  zoneIds: number[];
}
export interface AdminUserInput {
  username: string;
  email: string;
  /** Solo al crear; el backend lo ignora al editar. */
  password?: string;
  role: Role;
  storeId: number | null;
  zoneIds: number[];
  active?: boolean | null;
}

export interface CommissionConfig {
  basePct: number;
  thresholdPct: number;
  storesWithOwnThreshold: AdminStore[];
}
export interface CommissionInput { basePct: number; thresholdPct: number; }

/** Validación previa al envío; devuelve el mensaje de error o null. */
export function validateUserInput(u: AdminUserInput, creating: boolean): string | null {
  if (!u.username.trim()) return 'El usuario es obligatorio';
  if (!u.email.trim()) return 'El correo es obligatorio';
  if (creating && (u.password ?? '').length < 6) return 'La contraseña debe tener entre 6 y 40 caracteres';
  if ((u.role === 'STORE_ADMIN' || u.role === 'ADVISER') && u.storeId == null) return 'Este rol requiere una tienda';
  if (u.role === 'ZONE_COORDINATOR' && u.zoneIds.length === 0) return 'El coordinador de zona requiere al menos una zona';
  return null;
}
