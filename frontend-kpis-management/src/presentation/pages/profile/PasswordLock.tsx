import { motion, useReducedMotion } from 'framer-motion';
import { FaLock, FaLockOpen } from 'react-icons/fa';

const R = 46;
const C = 2 * Math.PI * R;
const GAP = 6; // separación entre segmentos, en unidades del trazo

/**
 * Candado rodeado por un anillo de segmentos: uno por regla de la contraseña.
 * Cada regla cumplida enciende su segmento; con todas, el candado se cierra en verde.
 * Es decorativo: la lista de reglas al lado lleva la información accesible.
 */
export function PasswordLock({ total, passed, empty }: { total: number; passed: number; empty: boolean }) {
  const reduce = useReducedMotion();
  const seg = C / total;
  const done = passed === total;
  const color = done ? '#10b981' : '#06b6d4';

  return (
    <div className="relative h-28 w-28 shrink-0" aria-hidden="true">
      <svg viewBox="0 0 110 110" className="h-full w-full -rotate-90">
        {Array.from({ length: total }, (_, i) => (
          <circle key={i} cx="55" cy="55" r={R} fill="none" strokeWidth="7" strokeLinecap="round"
            stroke="var(--b-strong)"
            strokeDasharray={`${seg - GAP} ${C - seg + GAP}`} strokeDashoffset={-i * seg} />
        ))}
        {Array.from({ length: total }, (_, i) => (
          <motion.circle key={`on-${i}`} cx="55" cy="55" r={R} fill="none" strokeWidth="7" strokeLinecap="round"
            stroke={color}
            strokeDasharray={`${seg - GAP} ${C - seg + GAP}`} strokeDashoffset={-i * seg}
            initial={false}
            animate={{ opacity: i < passed ? 1 : 0 }}
            transition={{ duration: reduce ? 0 : 0.25, delay: reduce ? 0 : i * 0.03 }} />
        ))}
      </svg>
      <motion.div
        className="absolute inset-0 flex items-center justify-center text-3xl"
        style={{ color: done ? '#10b981' : empty ? 'var(--t-muted)' : 'var(--t-secondary)' }}
        initial={false}
        animate={done && !reduce ? { scale: [1, 1.15, 1] } : { scale: 1 }}
        transition={{ duration: 0.35 }}
      >
        {done ? <FaLock /> : <FaLockOpen />}
      </motion.div>
    </div>
  );
}
