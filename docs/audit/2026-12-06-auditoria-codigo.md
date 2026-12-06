# Auditoría de código: KPIsManageX (2026-12-06)

Alcance: `backend-kpis-management` (Java/Spring, unas 7.000 líneas), `frontend-kpis-management` (React/TS, unas 19.000 líneas), `kpis-ml-service` (Python/FastAPI, unas 1.200 líneas). La landing (`landing-page-kpis`) es un submódulo y no se revisó.
Esta auditoría no modifica código. Lo único que cambió es la memoria del asistente, donde guardé el objetivo multitenant.

## 0. Estado de salud (verificado hoy)

| Chequeo | Resultado |
|---|---|
| Backend `mvnw test` | ✅ pasa: 40 tests en 7 clases |
| Frontend `vitest run` | ✅ pasa: 68 tests en 6 archivos |
| Frontend `tsc -b` | ✅ sin errores |
| Frontend `eslint .` | ❌ 13 errores y 22 warnings (el CI no corre lint) |
| ML service | ⚠️ 0 tests; hay cambios **sin commitear** (`insights.py`, `insight_service.py`, `requirements.txt`) |

**Qué cubren los tests hoy:** los parsers (CSV y Excel), el export de horarios, `MonthlySummaryService`, `SalesCalculator`, `buildAdviserPlan`, `format` y el tour del frontend.
**Qué no está cubierto:** las comisiones, las métricas del dashboard, la distribución del presupuesto y las exclusiones, las predicciones, la seguridad y roles, y el generador de horarios. Es decir, justo los cálculos de dinero y KPIs.

---

## 1. Seguridad (CRÍTICO, va antes que cualquier limpieza)

| # | Problema | Dónde | Impacto |
|---|---|---|---|
| S1 | **La contraseña de la BD de producción y el secreto JWT están en git** | `application.properties` (`spring.datasource.password=…`, `jwt.secret=…`) | Cualquiera con acceso al repo puede leer la BD y **firmar tokens de ADMIN**. Hay que rotar las dos y pasarlas a variables de entorno. |
| S2 | **`register` le da ROLE_ADMIN a todo usuario nuevo** | `AuthenticationServiceImpl.register` → `Set.of(roleUser, roleAdmin)` | No existe un usuario "solo lectura". |
| S3 | `register` exige `hasRole('MANAGER')`, pero `AdminInitializer` solo crea ADMIN, y `ROLE_USER` no se siembra | `AuthenticateController`, `AdminInitializer` | En una BD nueva nadie puede registrar usuarios. |
| S4 | **Endpoints públicos que exponen datos de negocio** | `SecurityConfiguration`: `/api/metrics/**` (todos los métodos), `GET /api/advisers/**` (ventas y comisiones), `GET /api/v1/budget-template/**`, `GET /api/v1/shift-templates/**`, `/actuator/**` | Ventas, metas y comisiones se pueden leer sin login. |
| S5 | Cualquier usuario autenticado (incluido ROLE_USER) puede **cambiar metas, totales mensuales, métricas de tienda y registrar ventas** | `/api/goals/**`, `/api/monthly-summary/**`, `/api/v1/store-metrics/**`, `/api/sales/add` no tienen regla de rol | Falta autorización. |
| S6 | La API de producción va por **HTTP plano** (`http://84.247.165.126:8080/api`) | `frontend/.env.production` | El token JWT y la contraseña del login viajan sin cifrar. |
| S7 | Reglas de seguridad muertas: `/api/v1/sales/**` (la ruta real es `/api/sales`) y el rol `ADVISER`, que no existe en `ERole` | `SecurityConfiguration` | Dan una falsa sensación de que algo está protegido. |
| S8 | El filtro JWT llama a `extractUsername()` **fuera** del `try`, así que un token expirado o malformado lanza una excepción no controlada | `JwtAuthenticationFilter` | El cliente no recibe un 401 limpio. |
| S9 | En `GlobalExceptionHandler` el `@ExceptionHandler(Exception.class)` atrapa `AccessDeniedException`, `ResourceNotFoundException`, `IllegalArgumentException` y los errores de validación | `GlobalExceptionHandler` | 403, 404 y 400 llegan al frontend como **500 "Error interno"**. |
| S10 | `show-sql=true` y `ddl-auto=update` en producción | `application.properties` | Logs ruidosos con datos, y el esquema cambia sin control (no hay migraciones). |

---

## 2. Bugs y lógica inconsistente (con impacto en los números)

**B1. Hay tres "fuentes de verdad" para la meta de un asesor:**
- `DailyBudgetDistribution` (plantilla diaria): es la real.
- `Goal` (`monthly_goal`): `distributeGoalsToAdvisers()` la sobrescribe con la meta **acumulada hasta ayer** en el momento de subir o editar el presupuesto, así que **se queda desactualizada** al día siguiente.
- `MonthlySummary.goal`: una copia de `Goal` hecha por `syncGoal`.

Cada servicio elige su propia fuente y su propio fallback:

| Lugar | Con plantilla | Sin plantilla (fallback) |
|---|---|---|
| `MetricsServiceImpl` (×3 métodos) | template | `Goal` (N+1 queries) |
| `CommissionServiceImpl.resolveStoreGoal` | template | `Goal` |
| `PredictionServiceImpl` (×2) | template | `MonthlySummary.goal` |
| `StoreMetricsServiceImpl.calculateTotalGoal` | **siempre `Goal`** (la copia desactualizada) | `Goal` |
| `AdviserMapper.getCurrentGoal` | luego se sobrescribe con `enrichGoal` | `Goal` |

El resultado es que el %PAF de `StoreMetrics` y otros KPIs pueden no coincidir entre pantallas. **Conviene tener un único `GoalResolver`.**

**B2. Ventas de la tienda con criterios distintos:** `getDashboardMetrics` y `computeStoreGoalAchievementPercent` suman **todos** los `MonthlySummary` del mes (incluidos los asesores inactivos), pero el promedio se divide solo entre los asesores activos que venden. Si un asesor se desactiva a mitad de mes, sus ventas cuentan para la tienda pero no para el promedio. Falta confirmar cuál es la regla de negocio que quieres.

**B3. Las ventas manuales se pierden al subir el CSV:** `upsertDailySales` borra todas las `Sale` del mes del asesor y `updateTotalSalesByAdviser` sobrescribe el total. Lo registrado con "Sumar venta" (`/api/sales/add`) desaparece. Si el CSV es la fuente de verdad, el botón manual sobra o necesita advertir al usuario.

**B4. No hay unique constraints** en `monthly_goal (adviser, year, month)` ni en `monthly_summary (adviser, year, month)`. Si dos subidas ocurren a la vez se crean duplicados, y `findByAdviserIdAndYearAndMonth` (que devuelve `Optional`) **revienta**.

**B5. `CsvUploadResponse.processedCount`** cuenta como procesados también a los vendedores ignorados (ADMIN/AUX).

**B6. Un asesor inactivo que aparece en el CSV** se reporta como "no encontrado" en lugar de procesarse o avisarse como inactivo.

**B7. `GET /api/v1/store-metrics` escribe en la BD** (`save` dentro de un GET y sin transacción).

**B8. El frontend llama a un endpoint que no existe:** `GET /monthly-summary/adviser/{id}?year` (en `MonthlySummaryApiRepository`). Solo lo usa `useMonthlySummary`, que es código muerto (ver la sección 4).

**B9. `ResourceNotFoundException` no tiene handler.** Por ejemplo, "No existe presupuesto para 12/2026" llega al frontend como un 500.

**B10. Dinero en `Double`** en entidades y cálculos. Las comisiones se redondean con `BigDecimal`, pero las sumas previas van en `double`. Es aceptable en pesos sin decimales; anótalo como deuda.

---

## 3. Rendimiento (va a doler con varias tiendas)

| # | Dónde | Problema |
|---|---|---|
| P1 | `PredictionServiceImpl.predictStoreClosing` | Por **cada asesor**: query de ventas, historial (**1 query por mes histórico**, por `toHistoricalMonthDto`) y `budgetTemplateService.getByYearAndMonth()` completo (plantilla + exclusiones), que es la misma plantilla recargada N veces. Con 10 asesores y 24 meses salen unas 300 queries por request. |
| P2 | `MetricsServiceImpl.getAtRiskAdvisers` | Una llamada HTTP **secuencial** al ML por asesor, y cada una repite P1. |
| P3 | `getAdviserInsight` | Repite cuatro veces la misma recolección de datos (closing, risk, patterns, anomalies) y además hace una llamada al LLM. |
| P4 | `computePartialWeekComparisons` | 2 queries por asesor; se resuelve con un `GROUP BY adviser`. |
| P5 | `AdviserMapper.calculateTotalSales` | Carga **todas las ventas históricas** de cada asesor (lazy, N+1) para un campo `sales` que hay que verificar si alguien usa. |
| P6 | `AdviserSalesReportServiceImpl.toResponse` | 1 query de WoW por asesor. |
| P7 | `CommissionServiceImpl.computeMonthlyCommissionsForAdviser` | 12 × (asesores + resúmenes + plantilla + distribuciones). |
| P8 | `MlServiceClient` | `.block()` sin timeout: si el ML se cuelga, el hilo de Tomcat se queda colgado. |

---

## 4. Código muerto (para borrar)

### Backend
- DTOs sin uso: `ExcludedAdviserInfo`, `GoalResponse`, `SaleResponse`.
- En `AdviserMapper`: `tMonthlySummaryDTO`, `toMonthlySummaryDTOList`, `getCurrentMonthSales` y un bloque `@AfterMapping` comentado.
- **Módulo `StoreMetrics` completo** (controller, service, mapper, entity, repo, DTOs): **el frontend no lo llama**, y el PAF ya se calcula desde la plantilla de presupuesto.
- `MetricsController.getAdviserMetrics` y `getAtRiskAdvisers`: el frontend no los llama. Antes de borrarlos hay que confirmar que ningún otro cliente los usa.
- Las reglas de seguridad muertas de S7.
- **`hs_err_pid13500.log` y `replay_pid13500.log` (2,5 MB) commiteados.**
- `AdviserService.addSale` + `SaleService.processSale`: son dos servicios para una sola operación, y el segundo vuelve a buscar el asesor.

### Frontend
- Archivos sin importar: `App.css`, `components/AdviserInfoBox.tsx`, `components/prediction/StoreClosingCard.tsx`, `components/prediction/StoreClosingDrawer.tsx`, `components/ui/gradient-card.tsx`, `hooks/useMonthlySummary.ts`, `hooks/useOnboarding.ts`, `stores/advisers/adviserMetrics.store.ts`, `core/interfaces/repositories/WeeklyComparisonRepository.ts`.
- Su cadena asociada: `GetMonthlySummaryUseCase` → `MonthlySummaryApiRepository` (que apunta al endpoint inexistente de B8).
- Carpetas vacías: `core/utils/`, `infrastructure/hooks/`, `core/usecases/weeklyComparison/`.
- **Dependencias duplicadas o sin uso:**
  - `@tabler/icons-react`: 0 usos.
  - Hay **dos librerías de toasts**: `react-toastify` (global) y `react-hot-toast` (solo `AdvisoryTeam` y `ScheduleGrid`).
  - Hay **dos de animación**: `framer-motion` (32 usos) y `motion` (3 usos), que son el mismo paquete.
  - Hay **cuatro de iconos**: `react-icons` (26 usos), `@heroicons` (4), `lucide-react` (3) y `@tabler` (0).
  - `@types/node` está en `dependencies` cuando va en dev.
  - `playwright` y `@tsparticles`: verificar si se usan (solo 1 uso de tsparticles).
- **Landing duplicada**: `pages/LandingPage.tsx` con sus efectos (`sparkles`, `stars-background`, `shooting-stars`, `cover`, `infinite-moving-cards`, tsparticles, `krumzi-video.mp4` dentro de `src/`) y además el repo aparte `landing-page-kpis`.

### ML service
- `scikit-learn`, `pandas` y `joblib` están en `requirements.txt` pero **nadie los importa**. Hacen pesada la imagen Docker sin aportar nada.

---

## 5. Duplicación (para unificar)

| Qué | Copias | Propuesta |
|---|---|---|
| Resolver la meta (plantilla o fallback) | 6 métodos en 4 servicios (ver B1) | Un `GoalResolver` con dos métodos: `upToDate(...)` y `fullMonth(...)` |
| Agrupar exclusiones por asesor (`groupingBy adviser → Set<LocalDate>`) | 4 veces en `BudgetTemplateServiceImpl` | Un helper privado |
| Meta por asesor = suma de `goalPerAdviser` menos los días excluidos | 3 veces (`calculateGoalsUpToDate`, `calculateFullMonth`, `distributeGoalsToAdvisers`) | Un único método con un parámetro de fecha de corte |
| Cálculo de `cutoff` y `firstDay`/`lastDay` | 4 veces en `PredictionServiceImpl` | Un record `MonthWindow` |
| `growthPercent` | `MetricsServiceImpl`, `AdviserSalesReportServiceImpl` y `computeSummary` | Una utilidad |
| `normalize()` de nombres | `AdviserSalesReportServiceImpl` y probablemente `SalesCsvParser` | Una utilidad |
| **Algoritmo de proyección en el ML** (blend bayesiano, días laborales restantes, proyección ponderada por presupuesto) | **3 copias**: `prediction_service`, `risk_service` y `store_service` | Una función `project(adviser_input)` en `sales_math.py` que usen las tres. Es el riesgo más alto: si una copia cambia y las otras no, el dashboard, el riesgo y el cierre de tienda dan números distintos. |
| % de cumplimiento en el frontend | 6 componentes calculan `sales / goal * 100` a mano | Usar el helper que ya existe en `presentation/lib/format.ts` |
| Patrones de acceso a la API en el frontend | Adviser, Budget y Prediction pasan por *use cases*; Schedule, ShiftTemplate y GenerationRule llaman al repositorio directo desde el store | Elegir **una** convención (ver la sección 7) |

---

## 6. Mantenibilidad

- **`InsightsPage.tsx` tiene 2.376 líneas**: es un único archivo con unos 40 componentes y hooks internos, y es el candidato número uno para dividir. Le siguen `SchedulePage` y `ScheduleGrid` (unas 635 líneas cada uno), `BudgetTemplatePage` (585) y `ReportPage` (567).
- `ScheduleExcelExportService` (469 líneas) está en `services/` sin interfaz, a diferencia del resto, y **hardcodea "TIENDA : LA ESTACION", el nombre del archivo, y los logos de PUMA y AMC**.
- `GenerationRuleController` usa los repositorios directamente, sin servicio, a diferencia del resto.
- Los errores se lanzan con `RuntimeException("Asesor no encontrado")` en lugar de las excepciones propias (`AdviserNotFoundException`), y por eso salen como 500.
- `CLAUDE.md` está **desactualizado** en varios puntos:
  - Dice Tailwind v4, pero el proyecto usa 3.3.
  - Dice Recharts, pero el proyecto usa chart.js.
  - Ubica `useAuth`/`useTheme` en `infrastructure/hooks`, pero esa carpeta está vacía y `useTheme` vive en `presentation/hooks`.
  - Dice que el ML no requiere variables de entorno, pero necesita `GEMINI_API_KEY`.
  - No menciona el módulo de horarios.
- El CI no corre `eslint`, y el servicio ML no tiene CI ni tests.

---

## 7. Preparación para multitenant (hoy: 0 %)

Hoy todo asume **una sola tienda**:

| Bloqueante | Dónde |
|---|---|
| Ninguna entidad tiene `store_id` | las 18 entidades |
| Unique constraints **globales** por periodo | `budget_template (year, month)`, `store_metrics (year, month)`, `weekly_top_product (year, week)`, `weekly_schedule.week_start` |
| Configuración de **fila única** | `ScheduleConfig` (`findFirstBy()`) |
| Reglas de negocio fijas en el código | Comisión del 1,2 % y umbral del 80 % (`CommissionServiceImpl`), turnos por defecto (`ScheduleConfig`) |
| Marca fija en el código | Export Excel ("LA ESTACION", logos PUMA/AMC) |
| Identidad sin tienda | El JWT solo lleva `roles`; `User` no tiene relación con ninguna tienda |
| Matching de asesores en el CSV por nombre **global** | `buildAdviserLookupMap` (dos tiendas con un "Juan Pérez" chocarían) |
| No hay migraciones de esquema | `ddl-auto=update` no sirve para añadir `store_id` y rellenarlo en datos existentes |
| `ProcessCsv` y `uploadBudget` no reciben tienda | Controllers |

**Consecuencia para la limpieza:** no conviene pulir a fondo los servicios que se van a reescribir con `store_id`. La limpieza que sí vale la pena antes de multitenant es:
1. Seguridad: S1 a S9.
2. Borrar el código muerto de la sección 4.
3. Unificar la fuente de verdad de las metas (B1) y la proyección del ML.
4. Escribir tests de caracterización sobre comisiones, métricas del dashboard y presupuesto, **antes** de tocarlos, para que el refactor multitenant no cambie ningún número.
5. Introducir Flyway con una migración base del esquema actual.

---

## 8. Lo que está bien (conservar)

- Las capas del backend son claras (controller → service → repository) y casi todo usa DTO records.
- Los parsers de Excel y CSV están aislados y tienen tests.
- `CommissionServiceImpl` redondea con `BigDecimal` y tiene constantes con nombre.
- El frontend tiene un composition root (`instances.ts`), un `apiClient` único con manejo de 401, y TypeScript compila sin errores.
- `buildAdviserPlan` es lógica pura extraída de la UI y cubierta por tests.
- El ML es stateless y tiene `sales_math.py` como base reutilizable (solo hay que usarlo de verdad, ver la sección 5).
- Hay CI con tests antes del deploy.
