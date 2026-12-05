package mx.edu.itch.eventoitch.clima.service;

import mx.edu.itch.eventoitch.clima.dto.ConsultaClimaRequest;
import mx.edu.itch.eventoitch.clima.dto.ConsultaClimaResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Consulta el pronóstico del horario de un evento y determina si hay riesgo meteorológico (escenario 3
 * del proyecto). Con riesgo pasa el evento a EN_RIESGO en ms-eventos; nunca lo cancela: la decision es del
 * organizador (escenario 4).
 */
public interface ConsultaClimaService {

    /**
     * Consulta al proveedor y guarda el resultado, o reutiliza una consulta reciente del mismo evento,
     * horario y lugar.
     *
     * @throws mx.edu.itch.eventoitch.clima.exception.SolicitudInvalidaException       si el horario es inválido,
     *         la fecha está fuera del rango de pronóstico o falta latitud o longitud
     * @throws feign.FeignException si la API externa falla o no responde
     */
    ResultadoConsulta consultar(ConsultaClimaRequest request);

    /**
     * @throws mx.edu.itch.eventoitch.clima.exception.RecursoNoEncontradoException si no existe
     */
    ConsultaClimaResponse obtener(Long id);

    /**
     * @throws mx.edu.itch.eventoitch.clima.exception.RecursoNoEncontradoException si el evento no tiene consultas
     */
    ConsultaClimaResponse obtenerUltima(Long eventoId);

    Page<ConsultaClimaResponse> historial(Long eventoId, Pageable pageable);

    /**
     * @param nueva {@code false} si se reutilizó una consulta reciente en lugar de llamar al proveedor
     */
    record ResultadoConsulta(ConsultaClimaResponse consulta, boolean nueva) {
    }
}
