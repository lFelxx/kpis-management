import { Navigate, Outlet } from 'react-router-dom';
import { useAuthStore } from '../stores/auth/auth.store';

/** Protege rutas hijas: sin el permiso (o ninguno de los alternativos en anyOf), vuelve al dashboard. */
export const RequirePermission = ({ permission, anyOf = [] }: { permission: string; anyOf?: string[] }) => {
  const allowed = useAuthStore((s) => [permission, ...anyOf].some(s.hasPermission));
  return allowed ? <Outlet /> : <Navigate to="/dashboard" replace />;
};
