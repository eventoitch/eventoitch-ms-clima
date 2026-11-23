package mx.edu.itch.eventoitch.clima.service;

import mx.edu.itch.eventoitch.clima.Configuraciones;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EvaluadorRiesgoTest {

    private final EvaluadorRiesgo evaluador = new EvaluadorRiesgo(Configuraciones.clima());

    @Test
    void sinRiesgoBajoLosUmbrales() {
        assertThat(evaluador.motivos(true, 59, 39.9, false)).isEmpty();
    }

    @Test
    void lluviaEnElUmbralEsRiesgo() {
        assertThat(evaluador.motivos(true, 60, 10, false)).hasSize(1);
    }

    @Test
    void acumulaTodosLosMotivos() {
        assertThat(evaluador.motivos(true, 90, 45, true)).hasSize(3);
    }

    @Test
    void espacioCerradoNuncaEstaEnRiesgo() {
        assertThat(evaluador.motivos(false, 100, 80, true)).isEmpty();
        assertThat(evaluador.mensaje(false, false)).isEqualTo(EvaluadorRiesgo.MENSAJE_ESPACIO_CERRADO);
    }

    @Test
    void mensajeDelDocumentoCuandoHayRiesgo() {
        assertThat(evaluador.mensaje(true, true)).isEqualTo("Evento en riesgo por condiciones meteorológicas");
    }
}
