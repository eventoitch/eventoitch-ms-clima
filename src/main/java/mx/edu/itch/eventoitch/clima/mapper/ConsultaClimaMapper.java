package mx.edu.itch.eventoitch.clima.mapper;

import lombok.RequiredArgsConstructor;
import mx.edu.itch.eventoitch.clima.dto.ConsultaClimaResponse;
import mx.edu.itch.eventoitch.clima.entity.ConsultaClima;
import mx.edu.itch.eventoitch.clima.service.CondicionClimatica;
import mx.edu.itch.eventoitch.clima.service.EvaluadorRiesgo;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConsultaClimaMapper {

    private final EvaluadorRiesgo evaluadorRiesgo;

    public ConsultaClimaResponse toResponse(ConsultaClima consulta) {
        boolean hayTormenta = CondicionClimatica.esTormenta(consulta.getCondicionClimatica());
        return new ConsultaClimaResponse(
                consulta.getId(),
                consulta.getEventoId(),
                consulta.getFechaEvento(),
                consulta.getHoraInicio(),
                consulta.getHoraFin(),
                consulta.isEsAlAireLibre(),
                consulta.getCiudad(),
                consulta.getLatitud(),
                consulta.getLongitud(),
                consulta.getTemperatura(),
                consulta.getProbabilidadLluvia(),
                consulta.getCondicionClimatica(),
                consulta.getVelocidadViento(),
                consulta.getFechaConsulta(),
                consulta.isAlertaRiesgo(),
                evaluadorRiesgo.mensaje(consulta.isEsAlAireLibre(), consulta.isAlertaRiesgo()),
                evaluadorRiesgo.motivos(consulta.isEsAlAireLibre(), consulta.getProbabilidadLluvia(),
                        consulta.getVelocidadViento(), hayTormenta));
    }
}
