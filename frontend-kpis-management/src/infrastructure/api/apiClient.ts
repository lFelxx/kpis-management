/**
 * Cliente HTTP centralizado para todas las peticiones a la API.
 * En cada petición:
 * - Añade el header Authorization cuando existe token.
 * - Si la respuesta es 401, elimina el token y redirige a /login.
 * Las rutas que requieren autenticación deben usar requireAuth: true para no enviar la petición sin token.
 */

const TOKEN_KEY = 'token';
const AUTH_HEADER = 'Authorization';
export const STORE_KEY = 'kpis.storeId';
const STORE_HEADER = 'X-Store-Id';

function clearSessionAndRedirect(): never {
  localStorage.removeItem(TOKEN_KEY);
  window.location.href = '/login';
  throw new Error('Sesión expirada o no autorizado');
}

/** Mensajes fijos del backend: solo estos dos errores significan "la tienda elegida no sirve". */
const STORE_REJECTIONS: Record<number, RegExp> = {
  400: /selecciona una tienda/i,
  403: /no tienes acceso a esta tienda/i,
};

async function storeRejected(response: Response): Promise<boolean> {
  const pattern = STORE_REJECTIONS[response.status];
  if (!pattern) return false;
  const body = await response.clone().json().catch(() => ({}));
  return pattern.test(body?.message ?? '');
}

/** Mensaje fijo del backend (JwtAuthenticationFilter) cuando la contraseña sigue siendo temporal. */
const PASSWORD_CHANGE_REQUIRED = /cambiar tu contraseña temporal/i;
export const PROFILE_PATH = '/profile';

let reloading = false; // varias peticiones en vuelo pueden fallar a la vez: una sola recarga

export interface RequestOptions extends RequestInit {
  /** Si true, la petición no se envía sin token y se redirige a login */
  requireAuth?: boolean;
}

/**
 * Realiza una petición HTTP. En cada llamada se aplica token y manejo 401.
 */
export async function request(url: string, init: RequestInit = {}, options: { requireAuth?: boolean } = {}): Promise<Response> {
  const { requireAuth = false } = options;
  const token = localStorage.getItem(TOKEN_KEY);

  if (requireAuth && !token) {
    clearSessionAndRedirect();
  }

  const headers = new Headers(init.headers as HeadersInit);
  if (!headers.has('Content-Type') && init.body != null && !(init.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
  }
  if (token) {
    headers.set(AUTH_HEADER, `Bearer ${token}`);
  }

  const storeId = localStorage.getItem(STORE_KEY);
  if (storeId) {
    headers.set(STORE_HEADER, storeId);
  }

  const response = await fetch(url, { ...init, headers });

  if (response.status === 401) {
    clearSessionAndRedirect();
  }
  if (response.status === 403 && window.location.pathname !== PROFILE_PATH) {
    const body = await response.clone().json().catch(() => ({}));
    if (PASSWORD_CHANGE_REQUIRED.test(body?.message ?? '')) {
      window.location.href = PROFILE_PATH;
      return response;
    }
  }
  if (storeId && (await storeRejected(response)) && !reloading) {
    // La tienda ya no es válida: se olvida y se recarga para elegir otra. Tras recargar, o hay una sola
    // tienda (visible por definición) o aparece el selector, así que no hay bucle. Otros 403 son permisos.
    reloading = true;
    localStorage.removeItem(STORE_KEY);
    window.location.reload();
  }

  return response;
}

export const apiClient = { request };
