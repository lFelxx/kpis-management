export interface NotificationService {
  showSuccess(message: string): void;
  showError(message: string): void;
  /** @param id evita apilar el mismo aviso si el usuario repite la acción */
  showInfo(message: string, id?: string): void;
  showWarning(message: string): void;
} 