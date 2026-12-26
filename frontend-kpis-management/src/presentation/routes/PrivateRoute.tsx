import { useEffect, useState } from "react";
import { useAuth } from "../hooks/useAuth"
import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuthStore } from "../stores/auth/auth.store";
import { useStoreSelectionStore } from "../stores/store/useStoreSelectionStore";
import { ReleaseTourHost } from "../components/tour/ReleaseTourHost";
import { canOpenPath } from "../../core/domain/auth/roles";

export const PrivateRoute = () =>{
    const { checkAuth } = useAuth();
    const [loading, setLoading] = useState(true);
    const [storesError, setStoresError] = useState<string | null>(null);
    const [isAuthenticated, setIsAuthenticated] = useState<boolean | null>(null);

    useEffect(() => {
        const verify = async () =>{
            const user = await checkAuth();
            // Con contraseña temporal el backend solo deja ver el perfil: no se piden tiendas
            if (user && !user.mustChangePassword) {
                // Sin tiendas cargadas las pantallas no pueden decidir qué header X-Store-Id enviar
                await useStoreSelectionStore.getState()
                    .load(useAuthStore.getState().hasPermission('STORES_VIEW'))
                    .catch((e: Error) => setStoresError(e.message));
            }
            setIsAuthenticated(!!user);
            setLoading(false);
        };
        verify();
    }, []);

    const mustChangePassword = useAuthStore((s) => s.user?.mustChangePassword ?? false);
    const role = useAuthStore((s) => s.user?.role);
    const { pathname } = useLocation();

    if (loading) {
        return (
          <div className="min-h-screen flex items-center justify-center bg-background">
            <div className="animate-spin h-10 w-10 border-4 border-primary border-t-transparent rounded-full"></div>
          </div>
        );
      }
    
      if (!isAuthenticated) return <Navigate to="/login" replace />;

      if (mustChangePassword) {
        return pathname === '/profile' ? <Outlet /> : <Navigate to="/profile" replace />;
      }
    
      if (storesError) {
        return (
          <div className="min-h-screen flex items-center justify-center p-6 bg-background">
            <p className="text-sm font-semibold" style={{ color: 'var(--t-primary)' }}>{storesError}. Recarga la página para reintentar.</p>
          </div>
        );
      }

      if (!canOpenPath(role, pathname)) return <Navigate to="/overview" replace />;

      return (
        <>
          <Outlet />
          <ReleaseTourHost />
        </>
      );
}