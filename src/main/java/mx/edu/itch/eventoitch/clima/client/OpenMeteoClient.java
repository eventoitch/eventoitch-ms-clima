package mx.edu.itch.eventoitch.clima.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

/**
 * API de pronóstico de Open-Meteo (sin API key). Con {@code url} fija no pasa por Eureka. Si falla, Feign lanza
 * {@code FeignException}, que el manejador global responde como 503. Las fechas van en ISO ({@code 2026-10-24});
 * sin {@code @DateTimeFormat} Feign usa el formato del idioma del sistema y la API las rechaza.
 */
@FeignClient(name = "open-meteo", url = "${clima.proveedor.url}")
public interface OpenMeteoClient {

    String VARIABLES_HORARIAS = "temperature_2m,precipitation_probability,weather_code,wind_speed_10m";

    @GetMapping("/v1/forecast")
    RespuestaOpenMeteo pronostico(@RequestParam("latitude") double latitud,
                                  @RequestParam("longitude") double longitud,
                                  @RequestParam("hourly") String variables,
                                  @RequestParam("timezone") String zonaHoraria,
                                  @RequestParam("start_date") @DateTimeFormat(iso = ISO.DATE) LocalDate desde,
                                  @RequestParam("end_date") @DateTimeFormat(iso = ISO.DATE) LocalDate hasta);

    /**
     * Pronóstico por hora de un solo día en la zona horaria indicada.
     */
    default List<PronosticoHora> pronosticoPorHora(double latitud, double longitud, LocalDate fecha, String zonaHoraria) {
        return pronostico(latitud, longitud, VARIABLES_HORARIAS, zonaHoraria, fecha, fecha).aHoras();
    }
}
