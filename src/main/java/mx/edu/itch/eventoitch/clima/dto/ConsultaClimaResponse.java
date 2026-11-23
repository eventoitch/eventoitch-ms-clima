package mx.edu.itch.eventoitch.clima.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * @param mensaje       texto para mostrar al organizador, por ejemplo "Evento en riesgo por condiciones meteorológicas"
 * @param motivosRiesgo condiciones que superan los umbrales; vacío si no hay riesgo
 */
public record ConsultaClimaResponse(
        Long id,
        Long eventoId,
        LocalDate fechaEvento,
        LocalTime horaInicio,
        LocalTime horaFin,
        boolean esAlAireLibre,
        String ciudad,
        Double latitud,
        Double longitud,
        Double temperatura,
        Integer probabilidadLluvia,
        String condicionClimatica,
        Double velocidadViento,
        Instant fechaConsulta,
        boolean alertaRiesgo,
        String mensaje,
        List<String> motivosRiesgo
) {
}
