import { describe, expect, it } from 'vitest';
import { filenameFromContentDisposition } from '@/infrastructure/api/contentDisposition';

describe('filenameFromContentDisposition', () => {
  it('prefiere filename* (RFC 5987) y decodifica UTF-8', () => {
    const h = `attachment; filename="HORARIO SEMANAL LA ESTACION 2026-12-07.xlsx"; filename*=UTF-8''HORARIO%20SEMANAL%20LA%20ESTACI%C3%93N%202026-12-07.xlsx`;
    expect(filenameFromContentDisposition(h)).toBe('HORARIO SEMANAL LA ESTACIÓN 2026-12-07.xlsx');
  });

  it('usa filename si no hay filename*', () => {
    expect(filenameFromContentDisposition('attachment; filename="a b.xlsx"')).toBe('a b.xlsx');
    expect(filenameFromContentDisposition('attachment; filename=plain.xlsx')).toBe('plain.xlsx');
  });

  it('devuelve null sin header o sin nombre', () => {
    expect(filenameFromContentDisposition(null)).toBeNull();
    expect(filenameFromContentDisposition('attachment')).toBeNull();
  });
});
