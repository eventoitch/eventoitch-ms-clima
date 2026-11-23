package mx.edu.itch.eventoitch.clima.service;

import mx.edu.itch.eventoitch.clima.config.ClimaProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Decide si las condiciones de un evento al aire libre representan un riesgo, según los umbrales
 * configurados. Solo informa: la decisión de mantener, mover, reprogramar o cancelar es del organizador.
 */
@Component
public class EvaluadorRiesgo {

    public static final String MENSAJE_RIESGO = "Evento en riesgo por condiciones meteorológicas";
    public static final String MENSAJE_SIN_RIESGO = "Sin riesgo meteorológico";
    public static final String MENSAJE_ESPACIO_CERRADO = "Evento en espacio cerrado: no se evalúa riesgo meteorológico";

    private final ClimaProperties.Riesgo umbrales;

    public EvaluadorRiesgo(ClimaProperties properties) {
        this.umbrales = properties.riesgo();
    }

    /**
     * @return las condiciones que superan algún umbral; vacía si no hay riesgo o el evento es en espacio cerrado
     */
    public List<String> motivos(boolean esAlAireLibre, int probabilidadLluvia, double velocidadViento, boolean hayTormenta) {
        List<String> motivos = new ArrayList<>();
        if (!esAlAireLibre) {
            return motivos;
        }
        if (probabilidadLluvia >= umbrales.probabilidadLluvia()) {
            motivos.add("Probabilidad de lluvia de " + probabilidadLluvia + "% (umbral " + umbrales.probabilidadLluvia() + "%)");
        }
        if (velocidadViento >= umbrales.velocidadViento()) {
            motivos.add("Viento de " + velocidadViento + " km/h (umbral " + umbrales.velocidadViento() + " km/h)");
        }
        if (hayTormenta) {
            motivos.add("Pronóstico de tormenta eléctrica");
        }
        return motivos;
    }

    public String mensaje(boolean esAlAireLibre, boolean alertaRiesgo) {
        if (!esAlAireLibre) {
            return MENSAJE_ESPACIO_CERRADO;
        }
        return alertaRiesgo ? MENSAJE_RIESGO : MENSAJE_SIN_RIESGO;
    }
}
