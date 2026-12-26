import { AuthRepository } from "../../domain/auth/AuthRepository";

export class ChangePasswordUseCase {
    constructor(private readonly authRepo: AuthRepository) {}

    execute(currentPassword: string, newPassword: string): Promise<void> {
        return this.authRepo.changePassword(currentPassword, newPassword);
    }
}
