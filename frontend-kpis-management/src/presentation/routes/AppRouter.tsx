import { Navigate, Route, Routes } from "react-router-dom";
import { LoginPage } from "../pages/LoginPage";
import { PrivateRoute } from "./PrivateRoute";
import { Dashboard } from "../pages/Dashboard";
import { AdviserDetailPage } from "../pages/AdviserDetailPage";
import { AdvisoryTeam } from "../pages/AdvisoryTeam";
import { ReportPage } from "../pages/ReportPage";
import { AdvisersPage } from "../pages/AdvisersPage";
import { BudgetTemplatePage } from "../pages/BudgetTemplatePage";
import { SalesReportUploadPage } from "../pages/SalesReportUploadPage";
import { InsightsPage } from "../pages/InsightsPage";
import { SchedulePage } from "../pages/SchedulePage";
import { AdminPage } from "../pages/AdminPage";
import { Layout } from "../components/Layout";
import { RequirePermission } from "./RequirePermission";
import { RequireOverview } from "./RequireOverview";
import { OverviewPage } from "../pages/OverviewPage";
import { PublicRoute } from "./PublicRoute";
import { ProfilePage } from "../pages/ProfilePage";

export const AppRouter = () => {
    return (
        <Routes>
            {/* RUTAS PÚBLICAS */}
            <Route element={<PublicRoute />}>
                <Route path="/" element={<Navigate to="/login" />} />
                <Route path="/login" element={<LoginPage />} />
            </Route>

            {/* RUTAS PRIVADAS CON LAYOUT */}
            <Route element={<PrivateRoute />}>
              <Route element={<Layout />}>
                <Route path="/profile" element={<ProfilePage />} />
                <Route path="/dashboard" element={<Dashboard />} />

                <Route element={<RequireOverview />}>
                    <Route path="/overview" element={<OverviewPage />} />
                </Route>

                <Route path="/advisers" element={<AdvisersPage />} />
                <Route path="/advisers/:id" element={<AdviserDetailPage />} />
                <Route path="/advisory-team" element={<AdvisoryTeam />} />
                <Route path="/report" element={<ReportPage />} />
                <Route path="/budget" element={<BudgetTemplatePage />} />
                <Route element={<RequirePermission permission="DATA_WRITE" />}>
                    <Route path="/sales-report" element={<SalesReportUploadPage />} />
                </Route>
                <Route element={<RequirePermission permission="STORES_MANAGE" anyOf={["GLOBAL_CONFIG"]} />}>
                    <Route path="/admin" element={<AdminPage />} />
                </Route>
                <Route path="/insights" element={<InsightsPage />} />
                <Route path="/schedule" element={<SchedulePage />} />
              </Route>
            </Route>

            {/* CUALQUIER RUTA NO DEFINIDA */}
            <Route path="*" element={<Navigate to="/" />} />
        </Routes>
    );
}