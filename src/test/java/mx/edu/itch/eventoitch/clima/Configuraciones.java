package mx.edu.itch.eventoitch.clima;

import mx.edu.itch.eventoitch.clima.config.ClimaProperties;

import java.time.Duration;

/**
 * Configuración de clima para pruebas unitarias, igual a los valores por defecto del servicio.
 */
public final class Configuraciones {

    private Configuraciones() {
    }

    public static ClimaProperties clima() {
        return new ClimaProperties(
                new ClimaProperties.Proveedor("America/Mexico_City", 16),
                new ClimaProperties.Ubicacion("Chilpancingo", 17.553, -99.504),
                new ClimaProperties.Riesgo(60, 40),
                new ClimaProperties.Cache(Duration.ofMinutes(30)));
    }
}
