import { Navigate, Outlet } from 'react-router-dom';
import { useAuthStore } from '../stores/auth/auth.store';
import { useStoreSelectionStore } from '../stores/store/useStoreSelectionStore';

/** Mis tiendas: el coordinador siempre (aunque su zona tenga una sola tienda), y quien ve todas o más de una. */
export const canSeeOverview = (hasPermission: (p: string) => boolean, visibleStores: number, role?: string | null) =>
  role === 'ZONE_COORDINATOR' || hasPermission('VIEW_ALL_STORES') || visibleStores > 1;

export const useCanSeeOverview = () => {
  const hasPermission = useAuthStore((s) => s.hasPermission);
  const count = useStoreSelectionStore((s) => s.stores.length);
  const role = useAuthStore((s) => s.user?.role);
  return canSeeOverview(hasPermission, count, role);
};

export const RequireOverview = () =>
  useCanSeeOverview() ? <Outlet /> : <Navigate to="/dashboard" replace />;
