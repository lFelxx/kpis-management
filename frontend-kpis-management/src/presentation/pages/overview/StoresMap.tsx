import { useMemo } from 'react';
import { motion } from 'framer-motion';
import { formatPercentage } from '../../lib/format';
import { COLOMBIA_DOTS, MAP_HEIGHT, MAP_WIDTH, project } from './colombiaDots';
import { achievementTone } from './storeTone';

export interface MapStore {
  id: number;
  name: string;
  zoneId: number | null;
  achievementPct: number;
  latitude: number;
  longitude: number;
}

interface Props {
  stores: MapStore[];
  selectedId: number | null;
  onSelect: (id: number) => void;
}

const PAD = 3;
const VIEW_W = MAP_WIDTH + PAD * 2;
const VIEW_H = MAP_HEIGHT + PAD * 2;
const VIEWBOX = `${-PAD} ${-PAD} ${VIEW_W} ${VIEW_H}`;

/** Mapa de puntos de Colombia: cada tienda late con el color de su cumplimiento y se une con arcos al centro de su zona. */
export default function StoresMap({ stores, selectedId, onSelect }: Props) {
  const placed = useMemo(() => stores.map((s) => ({ ...s, xy: project(s.latitude, s.longitude) })), [stores]);
  const arcs = useMemo(() => zoneArcs(placed), [placed]);
  const selected = placed.find((s) => s.id === selectedId);

  return (
    // El contenedor tiene la proporción exacta del viewBox: así la etiqueta HTML se ubica en % sobre el punto
    <div className="relative mx-auto h-full max-w-full" style={{ aspectRatio: `${VIEW_W} / ${VIEW_H}` }}>
      <svg viewBox={VIEWBOX} className="h-full w-full select-none" role="img" aria-label="Mapa de tiendas">
        <g fill="var(--t-micro)" opacity="0.35" aria-hidden="true">
          {Array.from({ length: COLOMBIA_DOTS.length / 2 }, (_, i) => (
            <circle key={i} cx={COLOMBIA_DOTS[i * 2]} cy={COLOMBIA_DOTS[i * 2 + 1]} r="0.28" />
          ))}
        </g>

        <g fill="none" strokeWidth="0.25" strokeLinecap="round" aria-hidden="true">
          {arcs.map((a, i) => (
            <motion.path key={a.key} d={a.d} stroke="#22d3ee" strokeOpacity="0.7"
              initial={{ pathLength: 0 }} animate={{ pathLength: 1 }} transition={{ duration: 1.2, delay: 0.3 + i * 0.12, ease: 'easeOut' }} />
          ))}
        </g>

        {placed.map((s) => {
          const { color } = achievementTone(s.achievementPct);
          const [x, y] = s.xy;
          const isSelected = s.id === selectedId;
          return (
            <g key={s.id} role="button" tabIndex={0} aria-label={`${s.name}, ${formatPercentage(s.achievementPct)}`} aria-pressed={isSelected}
              className="group cursor-pointer outline-none" onClick={() => onSelect(s.id)}
              onKeyDown={(e) => (e.key === 'Enter' || e.key === ' ') && onSelect(s.id)}>
              <motion.circle cx={x} cy={y} r="1" fill={color} initial={{ opacity: 0.6, r: 1 }}
                animate={{ opacity: 0, r: 3.2 }} transition={{ duration: 2, repeat: Infinity, ease: 'easeOut' }} />
              <circle cx={x} cy={y} r={isSelected ? 1.3 : 0.95} fill={color} stroke={isSelected ? '#fff' : 'none'} strokeWidth="0.3"
                className="transition-[r] duration-200 group-hover:[r:1.3] group-focus-visible:[r:1.3]"
                style={{ filter: `drop-shadow(0 0 1px ${color})` }} />
              <circle cx={x} cy={y} r="2.6" fill="transparent" />
            </g>
          );
        })}
      </svg>

      {selected && (
        <motion.span key={selected.id} initial={{ opacity: 0, y: 4 }} animate={{ opacity: 1, y: 0 }}
          className="pointer-events-none absolute -translate-x-1/2 -translate-y-full whitespace-nowrap rounded-lg px-2 py-1 text-xs font-bold shadow-lg"
          style={{
            left: `${((selected.xy[0] + PAD) / VIEW_W) * 100}%`, top: `calc(${((selected.xy[1] + PAD) / VIEW_H) * 100}% - 12px)`,
            background: 'var(--s-card-raised)', border: '1px solid var(--b-line)', color: 'var(--t-primary)', letterSpacing: 0,
          }}>
          {selected.name}
        </motion.span>
      )}
    </div>
  );
}

type Placed = MapStore & { xy: [number, number] };

/** Un arco de cada tienda al centro de su zona; la curva sube para que se lea como conexión, no como línea recta. */
function zoneArcs(stores: Placed[]) {
  const byZone = new Map<string, Placed[]>();
  stores.forEach((s) => byZone.set(String(s.zoneId), [...(byZone.get(String(s.zoneId)) ?? []), s]));
  return [...byZone.values()].filter((zone) => zone.length > 1).flatMap((zone) => {
    const hx = zone.reduce((sum, s) => sum + s.xy[0], 0) / zone.length;
    const hy = zone.reduce((sum, s) => sum + s.xy[1], 0) / zone.length;
    return zone.map((s) => {
      const [x, y] = s.xy;
      const lift = Math.hypot(x - hx, y - hy) * 0.35;
      return { key: `${s.zoneId}-${s.id}`, d: `M ${hx} ${hy} Q ${(hx + x) / 2} ${Math.min(hy, y) - lift} ${x} ${y}` };
    });
  });
}
