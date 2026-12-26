package com.fcastro.backend_kpis_management.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.time.DayOfWeek;

import org.junit.jupiter.api.Test;

import com.fcastro.backend_kpis_management.fixtures.BudgetWorkbook;
import com.fcastro.backend_kpis_management.model.dto.budget.ParsedBudgetTemplate;
import com.fcastro.backend_kpis_management.model.dto.budget.ParsedDayData;

class BudgetExcelParserTest {

    private final BudgetExcelParser parser = new BudgetExcelParser();

    private ParsedBudgetTemplate parse(int year, int month) {
        return parser.parse(new ByteArrayInputStream(BudgetWorkbook.xlsx(year, month)), year, month);
    }

    @Test
    void extraeElPresupuestoTotal() {
        assertThat(parse(2026, 5).totalBudget()).isEqualTo(BudgetWorkbook.TOTAL);
    }

    @Test
    void traeUnDiaPorCadaDiaDelMes_empezandoPorElPrimero() {
        ParsedBudgetTemplate mayo = parse(2026, 5);
        assertThat(mayo.days()).hasSize(31);
        assertThat(mayo.days().get(0).date().toString()).isEqualTo("2026-05-01");
        assertThat(mayo.days().get(0).date().getDayOfWeek()).isEqualTo(DayOfWeek.FRIDAY);
        assertThat(parse(2026, 2).days()).hasSize(28);
    }

    @Test
    void losPesosDeLosDiasDelMesSumanUno_yLosDeOtrosMesesNoEntran() {
        double total = parse(2026, 5).days().stream().mapToDouble(ParsedDayData::weightPercentage).sum();
        assertThat(total).isCloseTo(1.0, org.assertj.core.data.Offset.offset(1e-9));
    }

    @Test
    void ubicaLosAsesoresDeCadaDiaSegunSuDiaDeLaSemana() {
        assertThat(parse(2026, 5).days()).allSatisfy(d ->
                assertThat(d.adviserCount()).isEqualTo(d.date().getDayOfWeek() == DayOfWeek.SUNDAY ? 4 : 3));
    }

    @Test
    void archivoQueNoEsExcel_fallaConMensajeClaro() {
        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream("no es excel".getBytes()), 2026, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Error al procesar el archivo Excel");
    }
}
