package mx.edu.itch.eventoitch.clima.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.edu.itch.eventoitch.clima.dto.ConsultaClimaRequest;
import mx.edu.itch.eventoitch.clima.dto.ConsultaClimaResponse;
import mx.edu.itch.eventoitch.clima.service.ConsultaClimaService;
import mx.edu.itch.eventoitch.clima.service.ConsultaClimaService.ResultadoConsulta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * API de pronósticos de eventos. Consultar el clima (que llama a la API externa) es para ORGANIZADOR y
 * ADMINISTRADOR; ver resultados está abierto a cualquier usuario autenticado.
 */
@RestController
@RequestMapping("/api/v1/consultas-clima")
@RequiredArgsConstructor
public class ConsultaClimaController {

    private final ConsultaClimaService service;

    /**
     * Pronóstico del horario del evento con su nivel de riesgo (escenario 3). Reutiliza una consulta reciente
     * del mismo evento, horario y lugar para no llamar de más a la API externa. Con riesgo marca el evento EN_RIESGO en
     * ms-eventos (salvo que ya lo este o el organizador lo haya mantenido); nunca lo cancela. Solo
     * ORGANIZADOR y ADMINISTRADOR.
     *
     * @param request evento, fecha, horario, si es al aire libre y, opcionalmente, latitud y longitud (sin
     *                ellas se usa la ubicación del ITCH)
     * @return 201 con la consulta y el header {@code Location} si se consultó al proveedor; 200 si se
     *         reutilizó una reciente
     * @throws mx.edu.itch.eventoitch.clima.exception.SolicitudInvalidaException si el horario es inválido, la fecha está
     *         fuera del rango de pronóstico o falta latitud o longitud
     * @throws feign.FeignException si la API externa falla o no responde
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ORGANIZADOR', 'ADMINISTRADOR')")
    public ResponseEntity<ConsultaClimaResponse> consultar(@Valid @RequestBody ConsultaClimaRequest request) {
        ResultadoConsulta resultado = service.consultar(request);
        if (!resultado.nueva()) {
            return ResponseEntity.ok(resultado.consulta());
        }
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(resultado.consulta().id()).toUri();
        return ResponseEntity.created(ubicacion).body(resultado.consulta());
    }

    /**
     * Historial de consultas de un evento, la más reciente primero. Abierto a cualquier usuario autenticado.
     *
     * @param eventoId id del evento en ms-eventos
     * @param pageable {@code page}, {@code size} y {@code sort} (por defecto {@code fechaConsulta,desc})
     * @return 200 con la página de consultas; vacía si el evento no tiene consultas
     */
    @GetMapping
    public ResponseEntity<Page<ConsultaClimaResponse>> historial(
            @RequestParam Long eventoId,
            @PageableDefault(sort = "fechaConsulta", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(service.historial(eventoId, pageable));
    }

    /**
     * Consulta de clima por su id. Abierto a cualquier usuario autenticado.
     *
     * @param id id de la consulta
     * @return 200 con la consulta
     * @throws mx.edu.itch.eventoitch.clima.exception.RecursoNoEncontradoException si no existe
     */
    @GetMapping("/{id}")
    public ResponseEntity<ConsultaClimaResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(service.obtener(id));
    }

    /**
     * Última consulta del evento; la usa la vista del evento para mostrar la alerta vigente. Abierto a
     * cualquier usuario autenticado.
     *
     * @param eventoId id del evento en ms-eventos
     * @return 200 con la consulta más reciente
     * @throws mx.edu.itch.eventoitch.clima.exception.RecursoNoEncontradoException si el evento no tiene consultas
     */
    @GetMapping("/eventos/{eventoId}/ultima")
    public ResponseEntity<ConsultaClimaResponse> obtenerUltima(@PathVariable Long eventoId) {
        return ResponseEntity.ok(service.obtenerUltima(eventoId));
    }
}
