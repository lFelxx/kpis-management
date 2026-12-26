import { Fragment, useEffect } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { Outlet, useLocation } from "react-router-dom";
import { Sidebar } from "./Sidebar";
import { OnboardingWizard } from "./OnboardingWizard";
import { useSidebarStore } from "../stores/ui/sidebar.store";
import { useIsMobile } from "../hooks/useIsMobile";
import { useOnboardingStore } from "../stores/ui/onboarding.store";
import { useTourStore } from "../stores/ui/tour.store";
import { FiMenu } from "react-icons/fi";
import { StoreSwitcher } from "./StoreSwitcher";
import { useCanSeeOverview } from "../routes/RequireOverview";
import { STORELESS_PATHS } from "../../core/domain/auth/roles";

import { useStoreSelectionStore } from "../stores/store/useStoreSelectionStore";

/**
 * Marco de todas las pantallas privadas. Es una ruta padre: al navegar solo cambia el <Outlet />,
 * el sidebar y la barra de tienda se quedan montados (antes cada ruta montaba su propio Layout).
 */
export const Layout = () => {
  const storeId = useStoreSelectionStore((s) => s.storeId);
  const { isCollapsed, isMobileOpen, openMobile, closeMobile } = useSidebarStore();
  const { visible: onboardingVisible, dismiss: dismissOnboarding } = useOnboardingStore();
  // La guía de bienvenida espera a que se revise si hay recorrido de novedades, que la reemplaza
  const releaseChecked = useTourStore((s) => s.releaseChecked);
  const tourActive = useTourStore((s) => s.active !== null);
  const showOnboarding = onboardingVisible && releaseChecked && !tourActive;
  const isMobile = useIsMobile();
  const { pathname } = useLocation();
  // Quien ve varias tiendas necesita saber siempre en cuál está; las pantallas sin tienda no lo muestran
  const showStoreBar = useCanSeeOverview() && !STORELESS_PATHS.includes(pathname);

  useEffect(() => {
    closeMobile();
  }, [pathname, closeMobile]);

  return (
    <div className="flex min-h-screen bg-background">
      <Sidebar />

      {/* Backdrop para cerrar sidebar en mobile */}
      <AnimatePresence>
        {isMobile && isMobileOpen && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.2 }}
            onClick={closeMobile}
            className="fixed inset-0 z-40 bg-black/60 backdrop-blur-sm"
            aria-hidden="true"
          />
        )}
      </AnimatePresence>

      <motion.main
        className="flex-1 min-w-0"
        animate={{ marginLeft: isMobile ? 0 : (isCollapsed ? 68 : 288) }}
        transition={{ duration: 0.35, ease: [0.4, 0, 0.2, 1] }}
      >
        {/* Top bar solo en mobile */}
        {isMobile && (
          <div
            className="sticky top-0 z-30 flex items-center gap-3 px-4 py-3 backdrop-blur-md"
            style={{
              background: 'var(--s-sidebar)',
              borderBottom: '1px solid var(--b-line)',
            }}
          >
            <button
              onClick={openMobile}
              aria-label="Abrir menú"
              className="p-1.5 rounded-lg transition-colors cursor-pointer"
              style={{ color: 'var(--t-muted)' }}
            >
              <FiMenu size={20} />
            </button>
            <span
              className="text-sm font-bold tracking-tight"
              style={{ color: 'var(--t-secondary)' }}
            >
              KPIs Management
            </span>
          </div>
        )}

        {showStoreBar && (
          <div className="px-4 pt-4 sm:px-6 sm:pt-6 lg:px-8 lg:pt-8">
            <div className="mx-auto max-w-[1600px]"><StoreSwitcher /></div>
          </div>
        )}
        {/* Cambiar de tienda remonta solo la página, que vuelve a pedir sus datos */}
        <Fragment key={storeId ?? 'none'}><Outlet /></Fragment>
      </motion.main>

      <AnimatePresence>
        {showOnboarding && (
          <OnboardingWizard onDismiss={dismissOnboarding} />
        )}
      </AnimatePresence>
    </div>
  );
};
