export interface User {
    id: string;
    username: string;
    email: string;
    token: string;
    /** PLATFORM_ADMIN, COMPANY_ADMIN, NATIONAL_MANAGER, ZONE_COORDINATOR, STORE_ADMIN o ADVISER */
    role: string;
    /** DATA_READ, DATA_WRITE, VIEW_ALL_STORES, STORES_VIEW, STORES_MANAGE, GLOBAL_CONFIG... */
    permissions: string[];
    /** Contraseña temporal (alta o reset por un admin): solo puede ir a Mi perfil hasta cambiarla. */
    mustChangePassword?: boolean;
    /** Zona de su tienda o zonas que coordina; vacía si ve todas las tiendas. */
    zoneNames?: string[];
}
