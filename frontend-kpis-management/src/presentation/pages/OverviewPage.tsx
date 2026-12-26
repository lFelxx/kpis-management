import { useNavigate } from 'react-router-dom';
import { lazy, Suspense, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { FaCrown, FaDownload, FaExclamationTriangle, FaList, FaMapMarkedAlt, FaStore, FaTimes, FaUserTie } from 'react-icons/fa';
import { FaBullseye, FaChartLine, FaWandMagicSparkles } from 'react-icons/fa6';
import { exportOverviewUseCase, getOverviewUseCase, notificationService } from '../../core/instances/instances';
import { Overview, OverviewFilter, StoreOverview, ZoneOverview } from '../../core/domain/Overview/Overview';
import { accessScope } from '../../core/domain/auth/accessScope';
import { CutoffDateSelector } from '../components/CutoffDateSelector';
import { DashboardCard } from '../components/DashboardCard';
import { useAuthStore } from '../stores/auth/auth.store';
import { useStoreSelectionStore } from '../stores/store/useStoreSelectionStore';
import { switchStore } from '../stores/store/switchStore';
import { cutoffYearMonth, useReportingDateStore } from '../stores/ui/reportingDate.store';
import { formatCurrency, formatPercentage } from '../lib/format';
import { downloadBlob } from '../lib/download';
import { Panel, PanelTitle } from './overview/Panel';
import { StoreDetail } from './overview/StoreDetail';
import { StoreList } from './overview/StoreList';
import { achievementTone } from './overview/storeTone';
import type { MapStore } from './overview/StoresMap';

const StoresMap = lazy(() => import('./overview/StoresMap'));

type View = 'map' | 'list';
type OpenPath = '/dashboard' | '/schedule';

/** "Mis tiendas": lo que lleva cada tienda del alcance del usuario (su zona o toda la compañía). */
export function OverviewPage() {
  const user = useAuthStore((s) => s.user);
  const canExport = useAuthStore((s) => s.hasPermission('REPORTS_EXPORT'));
  const navigate = useNavigate();
  const stores = useStoreSelectionStore((s) => s.stores);
  const [zoneId, setZoneId] = useState<number | undefined>();
  const { data, loading, error, filter } = useOverview(zoneId);
  const [view, setView] = useState<View>('list');
  const [selectedId, setSelectedId] = useState<number | null>(null);

  const zones = useMemo(() => zonesOf(stores), [stores]);
  const mapStores = useMemo(() => (data ? locate(data.storeRanking, stores) : []), [data, stores]);
  const selected = data?.storeRanking.find((s) => s.storeId === selectedId) ?? null;

  const openStore = useCallback((id: number, path: OpenPath) => {
    switchStore(id);
    navigate(path);
  }, [navigate]);

  const handleExport = async () => {
    try {
      const { blob, filename } = await exportOverviewUseCase.execute(filter);
      downloadBlob(blob, filename ?? `DASHBOARD CENTRAL ${filter.year}-${String(filter.month).padStart(2, '0')}.xlsx`);
    } catch (e) {
      notificationService.showError((e as Error).message);
    }
  };

  return (
    <main className="min-h-screen flex-1 bg-background p-4 sm:p-6 lg:p-8">
      <div className="mx-auto max-w-[1600px] space-y-6">
        <header className="mb-6 md:mb-10">
          <span className="mb-2 block text-[10px] font-black uppercase tracking-[0.4em] text-emerald-600 dark:text-emerald-400">
            {accessScope(user) ?? 'Todas las zonas'}
          </span>
          <div className="flex flex-wrap items-end justify-between gap-4">
            <h1 className="text-2xl font-black tracking-tighter text-slate-900 dark:text-white sm:text-3xl lg:text-4xl">Mis tiendas</h1>
            <div className="flex flex-wrap items-center gap-3">
              {zones.length > 1 && (
                <select aria-label="Zona" value={zoneId ?? ''}
                  onChange={(e) => setZoneId(e.target.value === '' ? undefined : Number(e.target.value))}
                  className="cursor-pointer rounded-2xl px-3 py-2.5 text-sm font-semibold outline-none"
                  style={{ background: 'var(--s-card)', border: '1px solid var(--b-line)', color: 'var(--t-primary)' }}>
                  <option value="">Todas las zonas</option>
                  {zones.map(([id, name]) => <option key={id} value={id}>{name}</option>)}
                </select>
              )}
              <CutoffDateSelector />
              {canExport && (
                <button type="button" onClick={handleExport} className="btn-primary flex items-center gap-2">
                  <FaDownload aria-hidden="true" /> Descargar Excel
                </button>
              )}
            </div>
          </div>
          <p className="mt-1 max-w-md text-sm font-medium text-slate-500 dark:text-white/30">
            {data ? `${data.storeRanking.length} ${data.storeRanking.length === 1 ? 'tienda' : 'tiendas'} · ` : ''}cuánto lleva cada una frente a su meta.
          </p>
        </header>

        {error && <p role="alert" className="rounded-2xl border border-red-500/20 bg-red-500/10 p-3 text-sm text-red-700 dark:text-red-300">{error}</p>}
        {loading && !data && <p className="text-sm" style={{ color: 'var(--t-muted)' }}>Cargando…</p>}

        {data && (
          <>
            <KpiRow data={data} />

            <div className={`grid gap-4 ${data.storeRanking.length > 1 ? 'lg:grid-cols-3' : ''}`}>
              {data.storeRanking.length > 1 && <TopStores stores={data.storeRanking} onSelect={(id) => { setSelectedId(id); }} />}
              <BestAdviser zones={data.zones} />
            </div>

            <Panel labelledBy="stores-title" index={2} accent="#22d3ee" hover={false}>
              <div className="flex flex-wrap items-end justify-between gap-3 p-5">
                <PanelTitle id="stores-title" eyebrow="Ranking por cumplimiento">Avance por tienda</PanelTitle>
                <ViewToggle view={view} onChange={setView} />
              </div>
              {view === 'list' ? (
                <div className="border-t" style={{ borderColor: 'var(--b-subtle)' }}>
                  <StoreList stores={data.storeRanking} selectedId={selectedId} onSelect={setSelectedId} onOpen={openStore} />
                </div>
              ) : (
                <MapView stores={mapStores} ranking={data.storeRanking} selected={selected}
                  onSelect={setSelectedId} onOpen={openStore} />
              )}
            </Panel>

            {data.zones.length > 1 && <ZoneSummary zones={data.zones} />}
          </>
        )}
      </div>
    </main>
  );
}

function useOverview(zoneId: number | undefined) {
  const cutoffDate = useReportingDateStore((s) => s.cutoffDate);
  const [data, setData] = useState<Overview | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const filter = useMemo<OverviewFilter>(() => ({ ...cutoffYearMonth(cutoffDate), cutoffDate, zoneId }), [cutoffDate, zoneId]);

  useEffect(() => {
    let current = true;
    setLoading(true);
    setError(null);
    getOverviewUseCase.execute(filter)
      .then((o) => current && setData(o))
      .catch((e: Error) => current && setError(e.message))
      .finally(() => current && setLoading(false));
    return () => { current = false; };
  }, [filter]);

  return { data, loading, error, filter };
}

function zonesOf(stores: { zoneId?: number; zoneName?: string }[]) {
  const byId = new Map<number, string>();
  stores.forEach((s) => s.zoneId != null && byId.set(s.zoneId, s.zoneName ?? `Zona ${s.zoneId}`));
  return [...byId];
}

/** Une el avance de cada tienda con su ubicación; las que no tienen coordenadas quedan fuera del mapa. */
function locate(ranking: StoreOverview[], stores: { id: number; latitude?: number | null; longitude?: number | null }[]): MapStore[] {
  const byId = new Map(stores.map((s) => [s.id, s]));
  return ranking.flatMap((r) => {
    const s = byId.get(r.storeId);
    return s?.latitude != null && s.longitude != null
      ? [{ id: r.storeId, name: r.storeName, zoneId: r.zoneId ?? null, achievementPct: r.totals.achievementPct, latitude: s.latitude, longitude: s.longitude }]
      : [];
  });
}

function KpiRow({ data }: { data: Overview }) {
  const t = data.company;
  const projection = t.projectedAchievementPct != null ? formatPercentage(t.projectedAchievementPct) : 'Sin proyección';
  return (
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <DashboardCard index={0} icon={FaChartLine} color="bg-emerald-500" title="Venta" value={formatCurrency(t.sales)}
        description={`Meta a la fecha ${formatCurrency(t.goalToDate)}`} />
      <DashboardCard index={1} icon={FaBullseye} color="bg-cyan-500" title="Cumplimiento" value={formatPercentage(t.achievementPct)}
        valueColor={achievementTone(t.achievementPct).color} description="Contra la meta a la fecha" />
      <DashboardCard index={2} icon={FaWandMagicSparkles} color="bg-indigo-500" title="Proyección de cierre" value={projection}
        description={t.projectedSales != null ? formatCurrency(t.projectedSales) : `${t.storesWithoutProjection} tienda(s) sin datos del ML`} />
      <DashboardCard index={3} icon={FaExclamationTriangle} color="bg-amber-500" title="Tiendas en riesgo" value={data.atRiskStores.length}
        description="Proyectan bajo su umbral de comisión" />
    </div>
  );
}

const PODIUM = ['#fbbf24', '#cbd5e1', '#fb923c'];

function TopStores({ stores, onSelect }: { stores: StoreOverview[]; onSelect: (id: number) => void }) {
  const top = [...stores].sort((a, b) => b.totals.sales - a.totals.sales).slice(0, 3);
  return (
    <Panel labelledBy="top-title" index={0} accent="#fbbf24" className="lg:col-span-2">
      <div className="p-5">
        <PanelTitle id="top-title" eyebrow="Por venta del mes">
          <span className="flex items-center gap-2"><FaCrown className="text-amber-400" aria-hidden="true" /> Las 3 tiendas que más venden</span>
        </PanelTitle>
        <ol className="mt-5 grid gap-3 sm:grid-cols-3">
          {top.map((s, i) => (
            <motion.li key={s.storeId} initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.15 + i * 0.08 }}>
              <button type="button" onClick={() => onSelect(s.storeId)}
                className="relative h-full w-full overflow-hidden rounded-2xl p-4 text-left transition-transform hover:-translate-y-0.5 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400"
                style={{ background: `linear-gradient(160deg, ${PODIUM[i]}14, var(--s-subtle) 55%)`, border: '1px solid var(--b-subtle)' }}>
                <span className="absolute -right-1 -top-3 text-6xl font-black opacity-10" style={{ color: PODIUM[i] }} aria-hidden="true">{i + 1}</span>
                <span className="text-[10px] font-black uppercase tracking-[0.18em]" style={{ color: PODIUM[i] }}>Puesto {i + 1}</span>
                <span className="mt-1 block truncate font-black" style={{ color: 'var(--t-primary)' }}>{s.storeName}</span>
                <span className="mt-3 block text-xl font-black tracking-tight" style={{ color: 'var(--t-primary)', fontVariantNumeric: 'tabular-nums' }}>{formatCurrency(s.totals.sales)}</span>
                <span className="text-xs font-bold" style={{ color: achievementTone(s.totals.achievementPct).color }}>{formatPercentage(s.totals.achievementPct)} de la meta</span>
              </button>
            </motion.li>
          ))}
        </ol>
      </div>
    </Panel>
  );
}

function BestAdviser({ zones }: { zones: ZoneOverview[] }) {
  const best = zones.map((z) => z.bestAdviser).filter((a) => a != null)
    .sort((a, b) => b.goalAchievement - a.goalAchievement)[0];
  return (
    <Panel labelledBy="adviser-title" index={1} accent="#22d3ee">
      <div className="flex h-full flex-col p-5">
        <PanelTitle id="adviser-title" eyebrow="Mayor cumplimiento">
          <span className="flex items-center gap-2"><FaUserTie className="text-cyan-400" aria-hidden="true" /> Mejor asesor</span>
        </PanelTitle>
        {best ? (
          <div className="mt-5">
            <p className="truncate text-xl font-black" style={{ color: 'var(--t-primary)' }}>{best.adviserName}</p>
            <p className="flex items-center gap-1.5 text-sm" style={{ color: 'var(--t-muted)' }}><FaStore aria-hidden="true" /> {best.storeName}</p>
            <p className="mt-4 text-3xl font-black tracking-tighter text-emerald-400">{formatPercentage(best.goalAchievement)}</p>
            <p className="text-sm" style={{ color: 'var(--t-muted)' }}>de su meta · {formatCurrency(best.totalSales)} vendidos</p>
          </div>
        ) : (
          <p className="mt-5 text-sm" style={{ color: 'var(--t-muted)' }}>Aún no hay ventas este mes. Aparecerá cuando se cargue el primer reporte.</p>
        )}
      </div>
    </Panel>
  );
}

function ViewToggle({ view, onChange }: { view: View; onChange: (v: View) => void }) {
  const option = (value: View, label: string, Icon: typeof FaList) => (
    <button type="button" role="radio" aria-checked={view === value} onClick={() => onChange(value)}
      className="relative flex items-center gap-2 rounded-xl px-3.5 py-1.5 text-sm font-semibold"
      style={{ color: view === value ? '#fff' : 'var(--t-secondary)' }}>
      {view === value && <motion.span layoutId="view-pill" className="absolute inset-0 rounded-xl bg-emerald-500" transition={{ type: 'spring', stiffness: 400, damping: 32 }} />}
      <Icon aria-hidden="true" className="relative" /> <span className="relative">{label}</span>
    </button>
  );
  return (
    <div role="radiogroup" aria-label="Vista de tiendas" className="flex gap-1 rounded-2xl p-1" style={{ background: 'var(--s-subtle)', border: '1px solid var(--b-subtle)' }}>
      {option('list', 'Lista', FaList)}
      {option('map', 'Mapa', FaMapMarkedAlt)}
    </div>
  );
}

interface MapViewProps {
  stores: MapStore[];
  ranking: StoreOverview[];
  selected: StoreOverview | null;
  onSelect: (id: number | null) => void;
  onOpen: (id: number, path: OpenPath) => void;
}

const LEGEND = [['Al día', 100], ['Cerca', 90], ['Atrasada', 0]] as const;

function MapView({ stores, ranking, selected, onSelect, onOpen }: MapViewProps) {
  const located = new Set(stores.map((s) => s.id));
  const asideRef = useRef<HTMLElement>(null);
  // En pantallas angostas el detalle queda debajo del mapa: se lleva a la vista al elegir una tienda
  useEffect(() => {
    if (selected && window.matchMedia('(max-width: 1023px)').matches) asideRef.current?.scrollIntoView?.({ behavior: 'smooth', block: 'start' });
  }, [selected]);
  return (
    <div className="grid border-t lg:grid-cols-[minmax(0,1fr)_minmax(20rem,24rem)]" style={{ borderColor: 'var(--b-subtle)' }}>
      <div className="relative h-[22rem] p-4 sm:h-[28rem] lg:h-[36rem]"
        style={{ background: 'radial-gradient(ellipse 45% 55% at 50% 50%, color-mix(in oklch, #34d399 7%, transparent), transparent 70%)' }}>
        <Suspense fallback={<div className="h-full animate-pulse rounded-2xl" style={{ background: 'var(--s-subtle)' }} />}>
          <StoresMap stores={stores} selectedId={selected?.storeId ?? null} onSelect={onSelect} />
        </Suspense>
        <ul className="absolute bottom-4 left-4 flex gap-3 text-[10px] font-black uppercase tracking-[0.16em]" style={{ color: 'var(--t-micro)' }}>
          {LEGEND.map(([label, pct]) => (
            <li key={label} className="flex items-center gap-1.5">
              <span className="h-2 w-2 rounded-full" style={{ background: achievementTone(pct).color }} /> {label}
            </li>
          ))}
        </ul>
      </div>

      <aside ref={asideRef} className="scroll-mt-4 border-t p-5 lg:border-l lg:border-t-0" style={{ borderColor: 'var(--b-subtle)' }}>
        <AnimatePresence mode="wait" initial={false}>
          {selected ? (
            <motion.div key={selected.storeId} initial={{ opacity: 0, x: 16 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0, x: -16 }} transition={{ duration: 0.25 }}>
              <div className="mb-4 flex items-start justify-between gap-3">
                <div className="min-w-0">
                  <h3 className="truncate text-lg font-black" style={{ color: 'var(--t-primary)' }}>{selected.storeName}</h3>
                  {selected.zoneName && <p className="text-sm" style={{ color: 'var(--t-muted)' }}>{selected.zoneName}</p>}
                </div>
                <button type="button" onClick={() => onSelect(null)} aria-label="Cerrar detalle" className="rounded-xl p-2 hover:bg-[var(--s-subtle)]" style={{ color: 'var(--t-muted)' }}>
                  <FaTimes />
                </button>
              </div>
              <StoreDetail compact store={selected} onOpen={(path) => onOpen(selected.storeId, path)} />
            </motion.div>
          ) : (
            <motion.div key="pick" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}>
              <p className="mb-1 text-[10px] font-black uppercase tracking-[0.22em]" style={{ color: 'var(--t-micro)' }}>Elige una tienda</p>
              <p className="mb-4 text-sm" style={{ color: 'var(--t-muted)' }}>Toca un punto del mapa o una tienda de la lista.</p>
              <ul className="max-h-[26rem] space-y-1 overflow-y-auto pr-1">
                {ranking.map((s) => (
                  <li key={s.storeId}>
                    <button type="button" onClick={() => onSelect(s.storeId)}
                      className="flex w-full items-center justify-between gap-3 rounded-xl px-3 py-2 text-left text-sm transition-colors hover:bg-[var(--s-subtle)]">
                      <span className="flex min-w-0 items-center gap-2">
                        <span className="h-2 w-2 shrink-0 rounded-full" style={{ background: achievementTone(s.totals.achievementPct).color }} />
                        <span className="truncate font-semibold" style={{ color: 'var(--t-primary)' }}>{s.storeName}</span>
                        {!located.has(s.storeId) && <span className="shrink-0 text-[10px]" style={{ color: 'var(--t-micro)' }}>sin ubicación</span>}
                      </span>
                      <span className="font-black" style={{ color: achievementTone(s.totals.achievementPct).color, fontVariantNumeric: 'tabular-nums' }}>
                        {formatPercentage(s.totals.achievementPct)}
                      </span>
                    </button>
                  </li>
                ))}
              </ul>
              {stores.length < ranking.length && (
                <p className="mt-4 border-t pt-3 text-xs" style={{ color: 'var(--t-micro)', borderColor: 'var(--b-subtle)' }}>
                  Las tiendas sin ubicación no aparecen en el mapa. Se agrega en Administración → Tiendas.
                </p>
              )}
            </motion.div>
          )}
        </AnimatePresence>
      </aside>
    </div>
  );
}

function ZoneSummary({ zones }: { zones: ZoneOverview[] }) {
  return (
    <section aria-labelledby="zones-title" className="space-y-4">
      <PanelTitle id="zones-title" eyebrow="Comparativo">Por zona</PanelTitle>
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
        {zones.map((z, i) => {
          const tone = achievementTone(z.totals.achievementPct);
          return (
            <Panel key={z.zoneId ?? z.zoneName} as="div" index={i} accent={tone.color}>
              <div className="p-5">
                <h3 className="font-black" style={{ color: 'var(--t-primary)' }}>{z.zoneName}</h3>
                <p className="mt-3 text-3xl font-black tracking-tighter" style={{ color: tone.color }}>{formatPercentage(z.totals.achievementPct)}</p>
                <p className="text-sm" style={{ color: 'var(--t-muted)' }}>{formatCurrency(z.totals.sales)} de {formatCurrency(z.totals.goalToDate)}</p>
                {z.bestStore && <p className="mt-4 border-t pt-3 text-xs" style={{ color: 'var(--t-micro)', borderColor: 'var(--b-subtle)' }}>Mejor tienda: {z.bestStore.storeName}</p>}
              </div>
            </Panel>
          );
        })}
      </div>
    </section>
  );
}
