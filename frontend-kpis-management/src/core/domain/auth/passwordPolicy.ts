/**
 * Mismas reglas que el backend (security/PasswordPolicy.java): si cambias una, cambia la otra.
 * El backend es quien decide; aquí solo se muestran en vivo.
 */
export interface PasswordRule {
  id: string;
  label: string;
  test: (password: string, username: string) => boolean;
}

export const PASSWORD_MIN_LENGTH = 10;
const MAX_BYTES = 72; // BCrypt ignora lo que pase de 72 bytes

export const PASSWORD_RULES: PasswordRule[] = [
  { id: 'length', label: `Al menos ${PASSWORD_MIN_LENGTH} caracteres`, test: (p) => p.length >= PASSWORD_MIN_LENGTH && new TextEncoder().encode(p).length <= MAX_BYTES },
  { id: 'upper', label: 'Una mayúscula', test: (p) => /\p{Lu}/u.test(p) },
  { id: 'lower', label: 'Una minúscula', test: (p) => /\p{Ll}/u.test(p) },
  { id: 'digit', label: 'Un número', test: (p) => /\p{Nd}/u.test(p) },
  { id: 'trim', label: 'Sin espacios al inicio ni al final', test: (p) => p.length > 0 && p.trim() === p },
  { id: 'username', label: 'Que no contenga tu usuario', test: (p, u) => !u || !p.toLowerCase().includes(u.toLowerCase()) },
];

export function checkPassword(password: string, username: string) {
  const results = PASSWORD_RULES.map((r) => ({ ...r, ok: r.test(password, username) }));
  return { results, valid: results.every((r) => r.ok), passed: results.filter((r) => r.ok).length };
}
