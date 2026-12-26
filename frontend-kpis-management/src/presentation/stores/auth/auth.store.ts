import { create } from "zustand";
import { AuthCredentials } from "../../../core/domain/auth/AuthCredentials";
import { User } from "../../../core/domain/auth/User";
import {
    loginUseCase,
    logoutUseCase,
    getCurrentUserUseCase,
    changePasswordUseCase,
    notificationService,
} from "../../../core/instances/instances";
import { useStoreSelectionStore } from "../store/useStoreSelectionStore";

interface AuthState {
    user: User | null;
    isAuthenticated: boolean;
    loading: boolean;
    login: (credentials: AuthCredentials) => Promise<User | null>;
    logout: () => Promise<void>;
    checkAuth: () => Promise<User | null>;
    /** Única comprobación de permisos de la UI (DATA_WRITE, STORES_VIEW...). */
    hasPermission: (permission: string) => boolean;
    /** Lanza el error del backend para que el formulario lo muestre junto al campo. */
    changePassword: (currentPassword: string, newPassword: string) => Promise<void>;
}

export const useAuthStore = create<AuthState>((set, get) => ({
    user: null,
    isAuthenticated: false,
    loading: false,

    hasPermission: (permission) => get().user?.permissions?.includes(permission) ?? false,

    login: async (credentials: AuthCredentials) => {
        set({ loading: true });
        try {
            useStoreSelectionStore.getState().clear(); // otro usuario puede no ver la tienda guardada
            const user = await loginUseCase.execute(credentials);
            set({ user, isAuthenticated: true });
            notificationService.showSuccess(`Bienvenido, ${user.username}`);
            return user;
        } catch (error) {
            notificationService.showError((error as Error).message);
            set({ user: null, isAuthenticated: false });
            return null;
        } finally {
            set({ loading: false });
        }
    },

    logout: async () => {
        set({ loading: true });
        try {
            await logoutUseCase.execute();
            useStoreSelectionStore.getState().clear();
            set({ user: null, isAuthenticated: false });
        } catch (error) {
            notificationService.showError((error as Error).message);
        } finally {
            set({ loading: false });
        }
    },

    changePassword: async (currentPassword, newPassword) => {
        await changePasswordUseCase.execute(currentPassword, newPassword);
        const user = get().user;
        if (user) set({ user: { ...user, mustChangePassword: false } });
        notificationService.showSuccess('Contraseña actualizada');
    },

    checkAuth: async () => {
        set({ loading: true });
        try {
            const user = await getCurrentUserUseCase.execute();
            set({ user, isAuthenticated: !!user });
            return user;
        } catch (error) {
            notificationService.showError((error as Error).message);
            set({ user: null, isAuthenticated: false });
            return null;
        } finally {
            set({ loading: false });
        }
    },
}));
