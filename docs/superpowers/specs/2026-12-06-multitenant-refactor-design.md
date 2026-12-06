# Diseño: limpieza + multitenant (empresa → zonas → tiendas)

Fecha: 2026-12-06 · Estado: borrador para aprobación
Base: [auditoría del 2026-12-06](../../audit/2026-12-06-auditoria-codigo.md). Los códigos S#, B#, P# remiten a esa auditoría.

## 1. Intención

Hoy KPIsManageX sirve a una sola tienda: La Estación. La empresa tiene varias tiendas agrupadas en **zonas** (por ejemplo Periferia y Central, aunque pueden ser más). El objetivo es que:
- cada tienda opere su propio KPIsManageX: sube su CSV de ventas, su Excel de presupuesto y sus horarios;
- cada coordinador vea y gestione solo las tiendas de sus zonas;
- la gerencia nacional tenga un **dashboard central** que consolide todas las tiendas.

Antes de eso se limpia el código (seguridad, código muerto, duplicados) **sin cambiar los números** que hoy calcula la app.

## 2. Objetivos, no-objetivos y anti-objetivos

**Objetivos**
1. Cerrar los huecos de seguridad S1 a S10.
2. Borrar el código muerto y unificar la lógica duplicada que se va a tocar.
3. Escribir tests de caracterización que fijen los números actuales antes de refactorizar.
4. Separar los datos por tienda, con acceso por rol y por zona.
5. Construir el dashboard central: tiendas y zonas, rankings, cumplimiento, proyección, filtros y descarga de reportes.
6. Crear la administración de zonas, tiendas, usuarios y de la comisión global.

**No-objetivos (quedan para después)**
- Gamificación: solo se deja previsto el rol `ADVISER`, sin pantallas.
- Insights con Gemini (`/api/predictions/insights` y `/insights/adviser-summary` del ML): **no se toca**. Queda pendiente para mejorarlo después.
- Multi-empresa (SaaS).
- Comisiones para coordinadores o gerentes.
- PWA.
- Partir en módulos la lógica de horarios más allá de añadirle la tienda.

**Anti-objetivos (sería un fracaso aunque "funcione")**
- Que un coordinador o administrador de tienda vea datos de una tienda que no le corresponde.
- Que La Estación vea números distintos después de la migración, salvo los cambios intencionales de la §9.
- Que la migración de producción pierda datos o deje la app caída.
- Introducir capas o frameworks sin necesidad.

## 3. Restricciones

- El stack no cambia: Spring Boot 3.5 con Java 21, MySQL 8, React 19, Vite y Zustand, y FastAPI. **Sigue siendo MySQL y no hay que cambiar nada en Dokploy**, salvo las variables de entorno nuevas (F0).
- El repo de GitHub es **público**: ningún secreto puede volver a entrar a git.
- Se trabaja en **una sola rama larga** (`refactor/multitenant`), con un commit por paso. Al final de cada fase, los tests del backend, del frontend y del ML deben pasar.
- Hoy solo existe La Estación, y todos los datos actuales le pertenecen.
- En el frontend se mantiene la arquitectura actual: `core` (domain, usecases, interfaces), `infrastructure` y `presentation`.

## 4. Enfoques considerados (separación por tienda)

| Enfoque | Qué es | Decisión |
|---|---|---|
| **A. Columna `store_id` + filtro explícito** | Cada consulta recibe de forma visible las tiendas permitidas | **Elegido por el usuario**: simple, legible y fácil de probar; el dashboard central es la misma consulta con más tiendas. Su riesgo (olvidar el filtro) se cubre con tests de acceso por endpoint. |
| B. `store_id` + filtro automático de Hibernate | `@Filter` o `@TenantId` | Descartado: es "magia", el filtro no aplica a `findById` ni a SQL nativo, y `@TenantId` solo admite una tienda por sesión, lo que no sirve para un coordinador con varias. |
| C. Una BD o esquema por tienda | Aislamiento físico | Descartado: el dashboard central necesita sumar entre tiendas. |

## 5. Modelo de datos

### 5.1 Tablas nuevas

| Tabla | Campos | Notas |
|---|---|---|
| `zone` | `id`, `name` (único), `status` (`ACTIVE`/`INACTIVE`) | |
| `store` | `id`, `name` (único), `zone_id` (FK, not null), `status`, `commission_threshold_pct` (nullable, sobrescribe el global), `created_at` | El nombre aparece en el Excel de horarios. |
| `user_zone` | `user_id`, `zone_id` (PK compuesta) | Coordinador ↔ zona, de muchos a muchos. |
| `app_config` | `config_key` (PK), `config_value` | Claves iniciales: `commission.base_pct = 1.2` y `commission.threshold_pct = 80`. |

### 5.2 Cambios en tablas existentes

- **`advisers`:**
  - `+ store_id` (FK, not null). **El asesor nunca cambia de tienda.**
  - `active` (boolean) pasa a ser `status` (`ACTIVE` / `INACTIVE` / `DELETED`).
  - `DELETED` es un borrado lógico: el asesor no aparece en listados ni en el matching del CSV, y no se puede editar ni reactivar.
- **Datos que cuelgan del asesor** (`sales`, `monthly_goal`, `monthly_summary`, `adviser_sales_report`, `weekly_sales_comparison`, `adviser_daily_exclusion`, `schedule_slot`): **no llevan `store_id`**. Su tienda se obtiene por join con `advisers.store_id`, así no hay datos duplicados que puedan desincronizarse.
- **Tablas por periodo o configuración** (llevan `store_id` y cambian su unique):
  - `budget_template`: de `(year, month)` a `(store_id, year, month)`.
  - `weekly_top_product`: de `(year, week_number)` a `(store_id, year, week_number)`.
  - `weekly_schedule`: de `week_start` a `(store_id, week_start)`.
  - `schedule_config`: queda una fila por tienda, con `unique(store_id)`.
  - `shift_templates`: `+ store_id`.
  - `generation_rules`: obtiene la tienda a través de `shift_template`.
- **Uniques que faltan (B4):** `monthly_goal (adviser_id, year, month)` y `monthly_summary (adviser_id, year, month)`.
- **`users`:**
  - `+ role` (una sola columna enum), que reemplaza la tabla `user_roles` y la tabla `roles`.
  - `+ store_id` (nullable): solo para `STORE_ADMIN`, y para `ADVISER` en el futuro.
  - `+ adviser_id` (nullable): previsto para gamificación, sin uso por ahora.
- **Se borra:** `store_metrics` (B7 / pregunta 23).

### 5.3 Migraciones (Flyway)

- Se añade `flyway-core` y `flyway-mysql`, y se pasa de `ddl-auto=update` a `ddl-auto=validate`.
- **V1 – línea base:** el esquema actual, generado a partir del dump de producción. Producción se marca con `baseline-on-migrate`, así que V1 no se ejecuta allí.
- **V2 – limpieza:**
  - Antes de crear los uniques de `monthly_goal` y `monthly_summary`, la migración **detecta y consolida duplicados**. Si encuentra alguno, se queda con el de mayor `id` y lo registra en el log.
  - Borra `store_metrics`.
- **V3 – multitenant:**
  - Crea `zone`, `store`, `user_zone` y `app_config`.
  - Inserta la zona `Central` y la tienda `La Estación`.
  - Asigna esa tienda a todos los asesores, plantillas, horarios, configuración y turnos existentes.
  - Convierte `active` en `status`.
  - Migra los roles (ver la §6.3).
  - Cambia los uniques.
- **Prueba obligatoria antes de desplegar:** aplicar V1 a V3 sobre una copia local del dump de producción y comparar los números de la §8.

## 6. Roles, permisos y alcance

### 6.1 Roles

| Rol | Alcance | Puede |
|---|---|---|
| `PLATFORM_ADMIN` (desarrollador) | todas las tiendas | todo, incluida la gestión de zonas, tiendas, usuarios y la comisión global |
| `COMPANY_ADMIN` | todas las tiendas | ver y modificar los datos de cualquier tienda; **ver** zonas y tiendas (aún no gestionarlas) |
| `NATIONAL_MANAGER` | todas las tiendas | **solo lectura**: consultar, filtrar y descargar reportes |
| `ZONE_COORDINATOR` | tiendas de sus zonas | ver y modificar esas tiendas |
| `STORE_ADMIN` | su tienda | ver y modificar su tienda |
| `ADVISER` | (previsto) | sin pantallas por ahora |

### 6.2 Permisos (mapeo rol → permisos, en código)

Es un `enum Permission` más un `Map<Role, Set<Permission>>` en una sola clase. El JWT y Spring Security trabajan con permisos (`hasAuthority('DATA_WRITE')`), nunca con roles. **Pasarle a `COMPANY_ADMIN` la gestión de tiendas es añadir `STORES_MANAGE` a su conjunto: una línea de código.**

| Permiso | PLATFORM_ADMIN | COMPANY_ADMIN | NATIONAL_MANAGER | ZONE_COORDINATOR | STORE_ADMIN |
|---|---|---|---|---|---|
| `DATA_READ` | ✓ | ✓ | ✓ | ✓ | ✓ |
| `DATA_WRITE` (CSV, presupuesto, metas, asesores, horarios) | ✓ | ✓ | | ✓ | ✓ |
| `REPORTS_EXPORT` | ✓ | ✓ | ✓ | ✓ | ✓ |
| `VIEW_ALL_STORES` | ✓ | ✓ | ✓ | | |
| `STORES_VIEW` (listar zonas y tiendas) | ✓ | ✓ | ✓ | ✓ (las suyas) | |
| `STORES_MANAGE` (CRUD de zonas, tiendas y usuarios) | ✓ | | | | |
| `GLOBAL_CONFIG` (comisión global) | ✓ | | | | |

### 6.3 Migración de usuarios existentes

- El usuario de `app.admin.username` pasa a `PLATFORM_ADMIN`.
- Los demás usuarios existentes pasan a `STORE_ADMIN` de La Estación.
- *(Decisión del builder; el usuario puede corregirla.)*

### 6.4 Resolución del alcance en cada request

- El JWT lleva `userId`, `role` y `permissions`, **pero no las tiendas**. Las tiendas permitidas se calculan desde la BD en cada request (con una consulta pequeña), así un cambio de asignación aplica sin volver a iniciar sesión.
- Un único `StoreAccessService` concentra el control de acceso:
  - `visibleStoreIds(user)`: todas las tiendas, las de sus zonas o la suya, según el rol.
  - `requireStore(user, storeId)`: devuelve 403 si la tienda no es visible para ese usuario.
  - `requireWrite(user, storeId)`: además exige el permiso `DATA_WRITE`.
- **Pantallas de una tienda:**
  - El frontend envía el header `X-Store-Id` con la tienda seleccionada. `apiClient` lo inyecta igual que hoy inyecta el token.
  - Un `HandlerMethodArgumentResolver` convierte el header en un parámetro `@CurrentStore Long storeId` ya validado.
  - Para `STORE_ADMIN`, si falta el header se usa su propia tienda.
- **Pantallas consolidadas:** reciben filtros opcionales (`zoneId`, `storeIds`), que se intersectan siempre con `visibleStoreIds`.
- Cada servicio de datos recibe `storeId` (o `Collection<Long> storeIds`) y lo pasa a las consultas del repositorio. Ninguna consulta de negocio queda sin filtro de tienda.
- La única excepción son las de administración de plataforma, protegidas por `STORES_MANAGE`.

### 6.5 Endpoints públicos (S4, pregunta 32)

Solo quedan sin autenticación `/api/auth/login`, `/api/app/info` y `/actuator/health`. Todo lo demás requiere token.

## 7. Funcionalidad

### 7.1 Nivel tienda (lo que existe hoy, con la tienda añadida)
- **CSV de ventas:** cada tienda sube el suyo. El matching de vendedores se hace **por nombre solo entre los asesores de esa tienda**.
- **Asesores inactivos en el CSV:** sus ventas se procesan de todas formas y la respuesta los lista como `inactiveAdvisers` (B6, pregunta 21).
- **Asesores `DELETED`:** se ignoran, igual que los roles que no venden.
- **`processedCount`:** pasa a contar solo los vendedores realmente procesados (B5).
- **Presupuesto (Excel):** cada tienda sube el suyo, con un archivo por tienda y mes.
- **Botón "Sumar venta" (B3):** solo se habilita en meses en los que la tienda **no** tiene reporte CSV, es decir, sin `adviser_sales_report` para esa tienda y mes. El backend lo valida y devuelve 400 si ya hay CSV.
- **Horarios:**
  - Configuración, turnos y reglas propias de cada tienda.
  - El Excel exportado muestra el nombre de la tienda que sale de la BD.
  - Los logos son los mismos para todas.
  - El nombre del archivo pasa a ser `HORARIO SEMANAL <TIENDA> <semana>.xlsx`.
- **Comisión:** porcentaje base desde `app_config`. El umbral es `store.commission_threshold_pct` si existe; si no, el global. El cumplimiento se mide **por tienda**.
- **Producto top:** por tienda.

### 7.2 Dashboard central (nuevo; visible con `VIEW_ALL_STORES` o con más de una tienda visible)

- **Filtros:** año y mes, fecha de corte, zona y tienda.
- **Resumen de empresa** (o de la zona filtrada): venta, meta acumulada a la fecha, % de cumplimiento y proyección de cierre.
- **Por zona:** venta, meta, % de cumplimiento, **mejor tienda de la zona**, **mejor asesor de la zona** y **producto más vendido de la zona**. El producto de zona se calcula sumando las cantidades por SKU de los `weekly_top_product` de sus tiendas en las semanas del mes. *(Decisión del builder: si hace falta el detalle completo por SKU, se guardaría el top 5 por tienda.)*
- **Ranking de tiendas:** por % de cumplimiento, con proyección y nivel de riesgo.
- **Tiendas en riesgo:** proyección de cumplimiento por debajo del umbral de comisión.
- **Navegación:** desde una tienda se baja a su dashboard actual, que se abre con esa tienda seleccionada, y desde ahí al asesor.
- **Descarga de reportes (`REPORTS_EXPORT`):** Excel del dashboard central con los filtros aplicados (resumen por zona y ranking de tiendas) y Excel del reporte mensual de una tienda. Se usa Apache POI, que ya está en el proyecto.
- **Proyección:** la de zona y empresa es la **suma de las proyecciones de sus tiendas**, igual que hoy la de la tienda es la suma de la de sus asesores. La confianza combinada es la peor de las partes.
- **Rendimiento:** se hace una sola recolección de datos por tienda: plantilla, historial y ventas en lote, no por asesor y por mes (P1 y P2). Las llamadas al ML por tienda se hacen en paralelo, con un timeout de 10 s (P8).

### 7.3 Administración (nueva)
- **`STORES_MANAGE`:** CRUD de zonas, CRUD de tiendas (con su zona y umbral opcional), CRUD de usuarios (rol, tienda o zonas asignadas, activar o desactivar) y reseteo de contraseña.
- **`GLOBAL_CONFIG`:** pantalla de comisión global (porcentaje base y umbral). Muestra la lista de tiendas con umbral propio y ofrece un botón **"aplicar a todas"**, que borra esos umbrales propios. *(Decisión del builder.)*
- **Selector de tienda:** en la barra lateral, para quien ve más de una tienda. Persiste en `localStorage`.

## 8. Tests de caracterización (antes de refactorizar)

- Con **un mes real de La Estación** (CSV y Excel de presupuesto que el usuario proporciona, **sin commitearlos**, porque el repo es público y `.gitignore` ya excluye "archivos de test con datos reales"):
  - se capturan los resultados actuales como snapshots;
  - en el repo queda solo un fixture anonimizado (nombres falsos, mismas cifras) que reproduzca los números.
- **Qué se fija:**
  - comisiones (mensual y por año);
  - `getDashboardMetrics`;
  - goals up-to-date y full-month con exclusiones y overrides;
  - los totales tras procesar el CSV (summary, ventas diarias, WoW, UPT, ATV);
  - los payloads JSON que Java envía al ML (closing, risk, store-closing).
- **ML:** pytest con casos de `predict_closing`, `detect_risk` y `predict_store_closing` **antes** de unificar la proyección (pregunta 36). Si al unificar alguna copia da un resultado distinto, se para y se le muestra la diferencia al usuario antes de elegir.
- **Acceso:** por cada endpoint, un test de que un `ZONE_COORDINATOR` de otra zona recibe 403 y uno de que un `NATIONAL_MANAGER` recibe 403 al escribir.

## 9. Cambios intencionales en números

1. **El promedio de ventas del dashboard** se calcula solo con asesores activos que venden (B2, pregunta 19). El total de la tienda sigue incluyendo las ventas de los inactivos.
2. **Una sola fuente de la meta (B1):**
   - Un `GoalResolver` usa la plantilla diaria y, si no hay plantilla ese mes, `monthly_goal` (que es la meta manual, el fallback por cambios del POS).
   - `MonthlySummary.goal` deja de leerse para decidir la meta. El ML lo sigue recibiendo en el historial.
   - `distributeGoalsToAdvisers` deja de escribir `monthly_goal` con una copia desactualizada.
3. Cualquier diferencia que aparezca al unificar la proyección del ML se documenta y la aprueba el usuario.

## 10. Fases (una rama, en este orden)

| Fase | Contenido |
|---|---|
| **F0 – Seguridad** | Secretos a variables de entorno (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`); `show-sql=false`; registro sin `ROLE_ADMIN` automático (S2, S3); handlers 400/403/404 (S9, B9); JWT filter con `try` (S8); quitar reglas muertas (S7); cerrar endpoints públicos (S4); `.env.production` corregido; borrar `hs_err`/`replay` y añadir `*.log` a `.gitignore`. **El usuario cambia la contraseña de la BD y el secreto JWT en Dokploy antes de desplegar.** |
| **F1 – Tests de caracterización** | La §8 completa, en Java y en Python. |
| **F2 – Limpieza** | Código muerto de la auditoría §4: StoreMetrics, endpoints `/metrics/adviser` y `/metrics/at-risk`, `StoreClosingCard`/`StoreClosingDrawer`, el campo `sales`, DTOs y archivos sin uso, la `LandingPage` interna con sus efectos y video (`/` redirige a `/login`), dependencias (`react-hot-toast`, `motion`, `@tabler`, `lucide-react`, `@heroicons` → `react-toastify`, `framer-motion`, `react-icons`), y `scikit-learn`, `pandas` y `joblib` del ML. Unificaciones de la auditoría §5: `GoalResolver`, helpers del presupuesto, `MonthWindow`, `growthPercent`, `normalize`, la proyección del ML en `sales_math.project()` y el % de cumplimiento con `format.ts`. Bugs B1 a B7 y P1 a P8. Excepciones propias en lugar de `RuntimeException`. |
| **F3 – Flyway** | V1 (línea base) y V2 (limpieza), probados con el dump. |
| **F4 – Multitenant backend** | V3; entidades, roles y permisos; `StoreAccessService` y `@CurrentStore`; todos los servicios y repositorios con tienda; JWT nuevo; tests de acceso. |
| **F5 – Multitenant frontend** | Selector de tienda y `X-Store-Id` en `apiClient`; menú según permisos; Admin (zonas, tiendas, usuarios, comisión). |
| **F6 – Dashboard central** | Endpoints `/api/v1/overview` y su export a Excel; página central con filtros, rankings y drill-down. |
| **F7 – Cierre** | Partir `InsightsPage` (2.376 líneas) en componentes por sección; arreglar los errores de ESLint y añadir lint al CI; actualizar `CLAUDE.md`. |

## 10.1 Decisiones tras la revisión del builder

- **URL de la API (S6):** en producción, `VITE_API_URL` lo inyecta Dokploy como build arg, y el usuario confirma que ya sirve por HTTPS (`kpis-management.online`). Por eso se **elimina** el valor obsoleto `http://84.247.165.126:8080/api` de `.env.production`, y no se requiere trabajo de infraestructura. *(Decisión del builder.)*
- **Endpoint de insights:** aunque su lógica no se toca, también lleva `@CurrentStore` y control de acceso, porque no puede quedar abierto a cualquier tienda.
- **Fila del CSV con un vendedor de otra tienda:** se trata como "no encontrado", porque el matching es solo dentro de la tienda.
- **Despliegue (respuesta del usuario):**
  - **F0 sale primero y sola**, en la rama `fix/f0-security`. El usuario la revisa, la integra a `main` y la sube.
  - F1 a F7 van en `refactor/multitenant` y se despliegan juntos (backend, frontend y migraciones) en una sola ventana, después de probar la migración sobre el dump.
  - No se mantiene compatibilidad entre versiones viejas y nuevas.
- **Línea base del ML (respuesta del usuario):**
  - La referencia es la copia local, con el ajuste de devoluciones a `max(0, ventas)`. Se commitea antes de F1.
  - Gemini (insights) va en un commit aparte, sin cambios, y queda pendiente.
- **CI/CD y cobertura (pedido del usuario, va en F7):**
  - Agregar `eslint` al CI.
  - Medir cobertura con JaCoCo (backend), `vitest --coverage` (frontend) y pytest-cov (ML).
  - Crear un job de CI para el ML.
  - Los umbrales mínimos de cobertura empiezan en la cobertura real medida y suben fase a fase.

## 11. Lo que se deja al builder

- Los nombres exactos de clases, endpoints y DTOs nuevos, dentro de las convenciones actuales.
- La forma del fixture anonimizado.
- La estructura interna de las páginas nuevas, siguiendo las convenciones visuales de `CLAUDE.md`.
- El orden de los commits dentro de cada fase.
- Las consultas concretas para P1 a P7.

## 12. Insumos que el usuario debe aportar

1. El dump de la BD de producción, solo para uso local y sin commitearlo.
2. Un mes real de CSV y Excel con resultados que el usuario sepa que son correctos.
3. Haber cambiado la contraseña de la BD y el secreto JWT en Dokploy antes de desplegar F0.
