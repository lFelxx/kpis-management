import { AdminApiRepository } from "../../infrastructure/api/AdminApiRepository";
import { ManageZonesUseCase, ManageStoresUseCase, ManageUsersUseCase, ManageCommissionUseCase } from "../usecases/admin/AdminUseCases";
import { AdviserApiRepository } from "../../infrastructure/api/AdviserApiRepository";
import { ScheduleApiRepository } from "../../infrastructure/api/ScheduleApiRepository";
import { AppInfoApiRepository } from "../../infrastructure/api/AppInfoApiRepository";
import { PredictionApiRepository } from "../../infrastructure/api/PredictionApiRepository";
import { AdviserSalesReportApiRepository } from "../../infrastructure/api/AdviserSalesReportApiRepository";
import { BudgetTemplateApiRepository } from "../../infrastructure/api/BudgetTemplateApiRepository";
import { OverviewApiRepository } from "../../infrastructure/api/OverviewApiRepository";
import { GetOverviewUseCase, ExportOverviewUseCase } from "../usecases/overview/OverviewUseCases";
import { StoreApiRepository } from "../../infrastructure/api/StoreApiRepository";
import { AuthApiRepositoryHttp } from "../../infrastructure/api/AuthApiRepositoryHttp";
import { MonthlySummaryApiRepository } from "../../infrastructure/api/MonthlySummaryApiRepository";
import { ToastNotificationService } from "../../infrastructure/services/ToastNotificationService";
import { AdviserValidator } from "../domain/Adviser/AdviserValidator";
import { config } from "../../config/environment";

// Adviser use cases
import { CreateAdviserUseCase } from "../usecases/adviser/CreateAdviser";
import { DeleteAdviserUseCase } from "../usecases/adviser/DeleteAdviser";
import { GetAdviserByIdUseCase } from "../usecases/adviser/GetAdviserById";
import { GetAllAdvisersUseCase } from "../usecases/adviser/GetAllAdvisers";
import { HandleSumUseCase } from "../usecases/adviser/HandleSum";
import { UpdateAdviser } from "../usecases/adviser/UpdateAdviser";
import { UpdateGoalUseCase } from "../usecases/adviser/UpdateGoalUseCase";
import { UpdateMonthlySalesUseCase } from "../usecases/adviser/UpdateMonthlySalesUseCase";
import { UpdateAllGoalsUseCase } from "../usecases/adviser/UpdateAllGoalsUseCase";
import { GetDashboardMetricsUseCase } from "../usecases/adviser/GetDashboardMetricsUseCase";
import { GetDailyPulseUseCase } from "../usecases/metrics/GetDailyPulseUseCase";
import { GetMonthlyCommissionsUseCase } from "../usecases/adviser/GetMonthlyCommissionsUseCase";
import { GetStoreClosingUseCase } from "../usecases/prediction/GetStoreClosingUseCase";
import { GetAdviserRiskUseCase } from "../usecases/prediction/GetAdviserRiskUseCase";
import { GetAdviserClosingUseCase } from "../usecases/prediction/GetAdviserClosingUseCase";
import { GetAdviserPatternsUseCase } from "../usecases/prediction/GetAdviserPatternsUseCase";
import { GetAdviserAnomaliesUseCase } from "../usecases/prediction/GetAdviserAnomaliesUseCase";
import { GetAdviserInsightUseCase } from "../usecases/prediction/GetAdviserInsightUseCase";

// Auth use cases
import { LoginUseCase } from "../usecases/auth/LoginUseCase";
import { LogoutUseCase } from "../usecases/auth/LogoutUseCase";
import { GetCurrentUserUseCase } from "../usecases/auth/GetCurrentUserUseCase";
import { ChangePasswordUseCase } from "../usecases/auth/ChangePasswordUseCase";

// Monthly summary use cases
import { GetMonthlySummaryUseCase } from "../usecases/monthlySummary/GetMonthlySummaryUseCase";

// Adviser sales report use cases
import { UploadSalesReportUseCase } from "../usecases/adviserSalesReport/UploadSalesReportUseCase";
import { GetSalesReportUseCase } from "../usecases/adviserSalesReport/GetSalesReportUseCase";

// Budget template use cases
import { UploadBudgetTemplateUseCase } from "../usecases/budget/UploadBudgetTemplateUseCase";
import { GetBudgetTemplateUseCase } from "../usecases/budget/GetBudgetTemplateUseCase";
import { UpdateAdviserCountUseCase } from "../usecases/budget/UpdateAdviserCountUseCase";
import { ResetManualOverrideUseCase } from "../usecases/budget/ResetManualOverrideUseCase";
import { ToggleAdviserExclusionUseCase } from "../usecases/budget/ToggleAdviserExclusionUseCase";

// ─── Repositories ────────────────────────────────────────────────────────────
const adviserRepository = new AdviserApiRepository(config.apiUrl);
const predictionRepository = new PredictionApiRepository(config.apiUrl);
const authRepository = new AuthApiRepositoryHttp(config.apiUrl);
const monthlySummaryRepository = new MonthlySummaryApiRepository(config.apiUrl);
const budgetTemplateRepository = new BudgetTemplateApiRepository(config.apiUrl);
const adviserSalesReportRepository = new AdviserSalesReportApiRepository(config.apiUrl);

// ─── Services ────────────────────────────────────────────────────────────────
export const notificationService = new ToastNotificationService();
const adviserValidator = new AdviserValidator();

// ─── Adviser use cases ───────────────────────────────────────────────────────
export const createAdviserUseCase = new CreateAdviserUseCase(adviserRepository, adviserValidator);
export const updateAdviserUseCase = new UpdateAdviser(adviserRepository, adviserValidator);
export const getAllAdvisersUseCase = new GetAllAdvisersUseCase(adviserRepository);
export const deleteAdviserUseCase = new DeleteAdviserUseCase(adviserRepository);
export const getAdviserByIdUseCase = new GetAdviserByIdUseCase(adviserRepository);
export const handleSumUseCase = new HandleSumUseCase(adviserRepository);
export const updateGoalUseCase = new UpdateGoalUseCase(adviserRepository);
export const updateMonthlySalesUseCase = new UpdateMonthlySalesUseCase(adviserRepository);
export const updateAllGoalsUseCase = new UpdateAllGoalsUseCase(adviserRepository);
export const getDashboardMetricsUseCase = new GetDashboardMetricsUseCase(adviserRepository);
export const getDailyPulseUseCase = new GetDailyPulseUseCase(adviserRepository);
export const getMonthlyCommissionsUseCase = new GetMonthlyCommissionsUseCase(adviserRepository);

// ─── Auth use cases ──────────────────────────────────────────────────────────
export const loginUseCase = new LoginUseCase(authRepository);
export const logoutUseCase = new LogoutUseCase(authRepository);
export const getCurrentUserUseCase = new GetCurrentUserUseCase(authRepository);
export const changePasswordUseCase = new ChangePasswordUseCase(authRepository);

// ─── Monthly summary use cases ───────────────────────────────────────────────
export const getMonthlySummaryUseCase = new GetMonthlySummaryUseCase(monthlySummaryRepository);

// ─── Budget template use cases ───────────────────────────────────────────────
export const uploadBudgetTemplateUseCase = new UploadBudgetTemplateUseCase(budgetTemplateRepository);
export const getBudgetTemplateUseCase = new GetBudgetTemplateUseCase(budgetTemplateRepository);
export const updateAdviserCountUseCase = new UpdateAdviserCountUseCase(budgetTemplateRepository);
export const resetManualOverrideUseCase = new ResetManualOverrideUseCase(budgetTemplateRepository);
export const toggleAdviserExclusionUseCase = new ToggleAdviserExclusionUseCase(budgetTemplateRepository);

// ─── Prediction use cases ────────────────────────────────────────────────────
export const getStoreClosingUseCase = new GetStoreClosingUseCase(predictionRepository);
export const getAdviserRiskUseCase = new GetAdviserRiskUseCase(predictionRepository);
export const getAdviserClosingUseCase = new GetAdviserClosingUseCase(predictionRepository);
export const getAdviserPatternsUseCase = new GetAdviserPatternsUseCase(predictionRepository);
export const getAdviserAnomaliesUseCase = new GetAdviserAnomaliesUseCase(predictionRepository);
export const getAdviserInsightUseCase = new GetAdviserInsightUseCase(predictionRepository);

// ─── Adviser sales report use cases ──────────────────────────────────────────
export const uploadSalesReportUseCase = new UploadSalesReportUseCase(adviserSalesReportRepository);
export const getSalesReportUseCase = new GetSalesReportUseCase(adviserSalesReportRepository);

// ─── Schedule repository ──────────────────────────────────────────────────────
export const storeRepository = new StoreApiRepository(config.apiUrl);
export const scheduleRepository = new ScheduleApiRepository(config.apiUrl);

// ─── App info repository ──────────────────────────────────────────────────────
export const appInfoRepository = new AppInfoApiRepository(config.apiUrl);

// ─── Admin ────────────────────────────────────────────────────────────────────
const adminRepository = new AdminApiRepository(config.apiUrl);
export const manageZonesUseCase = new ManageZonesUseCase(adminRepository);
export const manageStoresUseCase = new ManageStoresUseCase(adminRepository);
export const manageUsersUseCase = new ManageUsersUseCase(adminRepository);
export const manageCommissionUseCase = new ManageCommissionUseCase(adminRepository);

// ─── Dashboard central ───────────────────────────────────────────────────────
const overviewRepository = new OverviewApiRepository(config.apiUrl);
export const getOverviewUseCase = new GetOverviewUseCase(overviewRepository);
export const exportOverviewUseCase = new ExportOverviewUseCase(overviewRepository);
