import { useEffect } from "react";
import { useAdvisersStore } from "../stores/advisers/advisers.store";
import { useReportingDateStore } from "../stores/ui/reportingDate.store";
import { Adviser } from "../../core/domain/Adviser/Adviser";
import { AddEditAdviserModal } from "../components/adviser/modals/AddEditAdviserModal";
import { useAdviserModalStore } from "../stores/modals/AdviserModalStore";
import { useAdviserUI } from "../hooks/useAdviserUI";
import { AdviserTable } from "../components/adviser/AdviserTable";
import { DeleteAdviserModal } from "../components/adviser/modals/DeleteAdviserModal";
import { useAuthStore } from "../stores/auth/auth.store";
import { SumSalesModal } from "../components/adviser/modals/SumSalesModal";
import { EditUptModal } from "../components/adviser/modals/EditUptModal";

const emptyAdviser: Adviser = {
  id: '',
  name: '',
  lastName: '',
  goalValue: 0,
  active: true,
  teamRole: 'ADVISER',
};

export const AdvisoryTeam = () => {
  const { advisers, fetchAdvisers } = useAdvisersStore();
  const { openModal } = useAdviserModalStore();
  const canWrite = useAuthStore((s) => s.hasPermission('DATA_WRITE'));
  const { openDeleteModal, openSumModal, openUptModal } = useAdviserUI();
  const cutoffDate = useReportingDateStore((s) => s.cutoffDate);

  useEffect(() => {
    fetchAdvisers(cutoffDate);
  }, [fetchAdvisers, cutoffDate]);

  const openAddModal = () => {
    openModal(emptyAdviser);
  };

  const openEditModal = (adviser: Adviser) => {
    openModal(adviser);
  };

  return (
    <div className="p-4 sm:p-6 bg-background">
      <AddEditAdviserModal />

      {/* Modal Eliminar */}
      <DeleteAdviserModal />

      {/* Modal Sumar Ventas */}
      <SumSalesModal />

      {/* Modal Editar UPT */}
      <EditUptModal />

      {/* Contenido principal */}
      <div className="container mx-auto px-2 sm:px-4 py-4 sm:py-8">
        <div className="mb-6 sm:mb-8 flex flex-col sm:flex-row sm:items-center gap-3 sm:gap-0 sm:justify-between">
          <div>
            <h1 className="text-xl sm:text-2xl lg:text-3xl font-bold text-foreground">Miembros del equipo</h1>
            <p className="text-muted-foreground mt-1 sm:mt-2 text-sm">Gestiona los miembros del equipo</p>
          </div>
          {canWrite && <button
            onClick={openAddModal}
            className="bg-primary hover:bg-primary/90 text-primary-foreground px-4 py-2 rounded-lg shadow-md transition-colors text-sm self-start sm:self-auto"
          >
            + Agregar integrante
          </button>}
        </div>

        {/* Tabla reutilizable */}
        <AdviserTable
          advisers={advisers}
          onEdit={openEditModal}
          onSum={openSumModal}
          onDelete={openDeleteModal}
          onEditUpt={openUptModal}
        />
      </div>
    </div>
  );
};
