package view;

import model.IncidentType;
import model.Severity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * APO II Entrega 3 - StatisticsFormatter: textos de la pantalla "Estadísticas".
 * El dibujo de las gráficas necesita una ventana JavaFX y se revisa ejecutando la aplicación.
 */
class StatisticsFormatterTest {

    @Test
    void duration_lessThanAMinute_showsOnlySeconds() {
        // Act + Assert
        assertEquals("42 s", StatisticsFormatter.duration(42));
        assertEquals("0 s", StatisticsFormatter.duration(0));
    }

    @Test
    void duration_moreThanAMinute_showsMinutesAndTwoDigitSeconds() {
        // Act + Assert
        assertEquals("2 min 05 s", StatisticsFormatter.duration(125.4));
        assertEquals("1 min 00 s", StatisticsFormatter.duration(59.6));
    }

    @Test
    void percent_fraction_showsOneDecimal() {
        // Act + Assert
        assertEquals("50.0 %", StatisticsFormatter.percent(0.5));
        assertEquals("33.3 %", StatisticsFormatter.percent(1.0 / 3));
    }

    @Test
    void invalidValues_areRejected() {
        // Act + Assert
        assertThrows(IllegalArgumentException.class, () -> StatisticsFormatter.duration(-1));
        assertThrows(IllegalArgumentException.class, () -> StatisticsFormatter.percent(1.5));
    }

    @Test
    void label_everyTypeAndSeverity_isDifferent() {
        // Act + Assert
        assertNotEquals(StatisticsFormatter.label(IncidentType.ACCIDENT), StatisticsFormatter.label(IncidentType.FIRE));
        assertNotEquals(StatisticsFormatter.label(IncidentType.ROBBERY), StatisticsFormatter.label(IncidentType.FIRE));
        assertEquals("Alta", StatisticsFormatter.label(Severity.HIGH));
        assertEquals("Baja", StatisticsFormatter.label(Severity.LOW));
    }
}
