package mx.edu.itch.eventoitch.clima.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

import java.util.Optional;

/**
 * Cliente de ms-eventos resuelto por Eureka. Reenvía el JWT del usuario (ver {@link EventosClientConfig});
 * un 404 remoto llega como {@link Optional#empty()}.
 * PENDIENTE: ms-eventos publica {@code /api/evento} en lugar de {@code /api/v1/eventos} (ESTANDARES.md);
 * ajustar la ruta cuando lo corrija.
 */
@FeignClient(name = "ms-eventos", path = "/api/evento",
        configuration = EventosClientConfig.class, dismiss404 = true)
public interface EventosClient {

    @GetMapping("/{id}")
    Optional<EventoRemoto> buscar(@PathVariable Long id);

    /**
     * Escenario 3: pasa el evento a EN_RIESGO para que el organizador decida (escenario 4). ms-eventos lo
     * permite solo a ORGANIZADOR y ADMINISTRADOR, igual que la consulta de clima.
     */
    @PutMapping("/{id}/en-riesgo")
    void marcarEnRiesgo(@PathVariable Long id);
}
