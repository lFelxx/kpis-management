import { RiskLevel } from '../../../core/domain/Prediction/StoreClosingPrediction';
import { EMERALD, CYAN, AMBER, RED, ORANGE } from '../../lib/colors';

export const DAY_ES: Record<string, string> = {
  monday: 'Lun', tuesday: 'Mar', wednesday: 'Mié', thursday: 'Jue',
  friday: 'Vie', saturday: 'Sáb', sunday: 'Dom',
  lunes: 'Lun', martes: 'Mar', miércoles: 'Mié', jueves: 'Jue',
  viernes: 'Vie', sábado: 'Sáb', domingo: 'Dom',
};
export function toDayEs(day: string): string {
  return DAY_ES[day?.toLowerCase()] ?? day?.slice(0, 3) ?? '?';
}

export { EMERALD, CYAN, AMBER, RED, ORANGE };

export const DAY_NAMES_EN = ['sunday','monday','tuesday','wednesday','thursday','friday','saturday'];


// ── Risk / Alert configs ──────────────────────────────────────────────────────

export const RISK_ORDER: RiskLevel[] = ['critical', 'high', 'medium', 'low'];

export const RISK_CONFIG: Record<RiskLevel, { label: string; color: string; bg: string }> = {
  critical: { label: 'Crítico', color: RED,    bg: `${RED}12`    },
  high:     { label: 'Alto',    color: ORANGE, bg: `${ORANGE}12` },
  medium:   { label: 'Medio',   color: AMBER,  bg: `${AMBER}12`  },
  low:      { label: 'Bajo',    color: EMERALD,bg: `${EMERALD}12`},
};

export const ALERT_CONFIG: Record<string, { label: string; color: string }> = {
  safe:     { label: 'Seguro',   color: EMERALD },
  watch:    { label: 'Vigilar',  color: AMBER   },
  warning:  { label: 'Alerta',   color: ORANGE  },
  critical: { label: 'Crítico',  color: RED     },
};
