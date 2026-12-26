/** Roles del backend (enum Role). El orden es de mayor a menor alcance. */
export const ROLES = ['PLATFORM_ADMIN', 'COMPANY_ADMIN', 'NATIONAL_MANAGER', 'ZONE_COORDINATOR', 'STORE_ADMIN', 'ADVISER'] as const;
export type Role = (typeof ROLES)[number];

/** Único lugar con los nombres visibles de los roles: cámbialos aquí y cambian en toda la app. */
export const ROLE_LABELS: Record<Role, string> = {
  PLATFORM_ADMIN: 'Administrador de plataforma',
  COMPANY_ADMIN: 'Administrador de compañía',
  NATIONAL_MANAGER: 'Gerente nacional',
  ZONE_COORDINATOR: 'Coordinador de zona',
  STORE_ADMIN: 'Administrador de tienda',
  ADVISER: 'Asesor',
};

/** Nombre visible de un rol; si el backend manda uno desconocido se muestra tal cual. */
export function roleLabel(role: string | null | undefined): string {
  if (!role) return 'Usuario';
  return ROLE_LABELS[role as Role] ?? role;
}

/** Pantallas del coordinador de zona: sus tiendas y, de la tienda que abra, el dashboard, el reporte y el horario. */
const ZONE_COORDINATOR_PATHS = ['/overview', '/dashboard', '/report', '/schedule', '/profile'];

/** Pantallas que no dependen de una tienda activa. */
export const STORELESS_PATHS = ['/overview', '/profile', '/admin'];

/** Si el rol puede abrir la ruta. Solo el coordinador tiene la lista cerrada; el resto se decide por permisos. */
export function canOpenPath(role: string | null | undefined, path: string): boolean {
  return role !== 'ZONE_COORDINATOR' || ZONE_COORDINATOR_PATHS.includes(path);
}

/** Pantalla de inicio: el coordinador entra por sus tiendas, el resto por el dashboard de su tienda. */
export const homePath = (role: string | null | undefined) => (role === 'ZONE_COORDINATOR' ? '/overview' : '/dashboard');
