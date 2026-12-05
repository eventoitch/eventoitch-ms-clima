package mx.edu.itch.eventoitch.clima.service.impl;

import mx.edu.itch.eventoitch.clima.Configuraciones;
import feign.FeignException;
import mx.edu.itch.eventoitch.clima.client.EventoRemoto;
import mx.edu.itch.eventoitch.clima.client.EventosClient;
import mx.edu.itch.eventoitch.clima.client.PronosticoHora;
import mx.edu.itch.eventoitch.clima.client.OpenMeteoClient;
import mx.edu.itch.eventoitch.clima.dto.ConsultaClimaRequest;
import mx.edu.itch.eventoitch.clima.entity.ConsultaClima;
import mx.edu.itch.eventoitch.clima.exception.ConflictoException;
import mx.edu.itch.eventoitch.clima.exception.RecursoNoEncontradoException;
import mx.edu.itch.eventoitch.clima.exception.ServicioNoDisponibleException;
import mx.edu.itch.eventoitch.clima.exception.SolicitudInvalidaException;
import mx.edu.itch.eventoitch.clima.mapper.ConsultaClimaMapper;
import mx.edu.itch.eventoitch.clima.repository.ConsultaClimaRepository;
import mx.edu.itch.eventoitch.clima.service.ConsultaClimaService.ResultadoConsulta;
import mx.edu.itch.eventoitch.clima.service.EvaluadorRiesgo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultaClimaServiceImplTest {

    /** 2026-10-22 12:00 en Chilpancingo. */
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-10-22T18:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate MANANA = LocalDate.of(2026, 10, 23);
    private static final String ZONA = "America/Mexico_City";

    @Mock
    private ConsultaClimaRepository repository;
    @Mock
    private OpenMeteoClient proveedor;
    @Mock
    private EventosClient eventosClient;

    private ConsultaClimaServiceImpl service;

    @BeforeEach
    void setUp() {
        EvaluadorRiesgo evaluador = new EvaluadorRiesgo(Configuraciones.clima());
        service = new ConsultaClimaServiceImpl(repository, proveedor, eventosClient, evaluador, new ConsultaClimaMapper(evaluador),
                Configuraciones.clima(), RELOJ);
        lenient().when(repository.buscarRecientes(anyLong(), any(), any(), any(), anyDouble(), anyDouble(), anyBoolean(), any()))
                .thenReturn(List.of());
        lenient().when(eventosClient.buscar(1L)).thenReturn(Optional.of(evento(true, "PROGRAMADO", 1)));
        lenient().when(repository.save(any(ConsultaClima.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void resumeSoloLasHorasDelEventoYDetectaRiesgo() {
        when(proveedor.pronosticoPorHora(17.553, -99.504, MANANA, ZONA)).thenReturn(List.of(
                hora(9, 18, 10, 1, 5),
                hora(10, 20, 30, 2, 8),
                hora(11, 22, 70, 61, 12),
                hora(12, 24, 95, 95, 50)));

        ResultadoConsulta resultado = service.consultar(request(LocalTime.of(10, 30), LocalTime.of(12, 0), true));

        var consulta = resultado.consulta();
        assertThat(resultado.nueva()).isTrue();
        assertThat(consulta.temperatura()).isEqualTo(21.0);
        assertThat(consulta.probabilidadLluvia()).isEqualTo(70);
        assertThat(consulta.condicionClimatica()).isEqualTo("Lluvia");
        assertThat(consulta.velocidadViento()).isEqualTo(12.0);
        assertThat(consulta.alertaRiesgo()).isTrue();
        assertThat(consulta.mensaje()).isEqualTo("Evento en riesgo por condiciones meteorológicas");
        assertThat(consulta.ciudad()).isEqualTo("Chilpancingo");
    }

    @Test
    void eventoEnEspacioCerradoNoTieneAlerta() {
        when(eventosClient.buscar(1L)).thenReturn(Optional.of(evento(false, "PROGRAMADO", 1)));
        when(proveedor.pronosticoPorHora(17.553, -99.504, MANANA, ZONA)).thenReturn(List.of(hora(10, 20, 100, 95, 60)));

        var consulta = service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), false)).consulta();

        assertThat(consulta.alertaRiesgo()).isFalse();
        assertThat(consulta.motivosRiesgo()).isEmpty();
    }

    @Test
    void reutilizaConsultaRecienteSinLlamarAlProveedor() {
        ConsultaClima previa = new ConsultaClima();
        previa.setId(5L);
        previa.setCondicionClimatica("Nublado");
        previa.setProbabilidadLluvia(10);
        previa.setVelocidadViento(5.0);
        when(repository.buscarRecientes(eq(1L), any(), any(), any(), anyDouble(), anyDouble(), anyBoolean(),
                eq(Instant.parse("2026-10-22T17:30:00Z")))).thenReturn(List.of(previa));

        ResultadoConsulta resultado = service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true));

        assertThat(resultado.nueva()).isFalse();
        assertThat(resultado.consulta().id()).isEqualTo(5L);
        verify(proveedor, never()).pronosticoPorHora(anyDouble(), anyDouble(), any(), any());
    }

    @Test
    void rechazaFechaFueraDelRangoDePronostico() {
        var lejana = new ConsultaClimaRequest(1L, LocalDate.of(2026, 11, 7), LocalTime.of(10, 0), LocalTime.of(11, 0),
                true, null, null, null);
        var pasada = new ConsultaClimaRequest(1L, LocalDate.of(2026, 10, 21), LocalTime.of(10, 0), LocalTime.of(11, 0),
                true, null, null, null);

        assertThatThrownBy(() -> service.consultar(lejana)).isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> service.consultar(pasada)).isInstanceOf(SolicitudInvalidaException.class);
    }

    @Test
    void rechazaHorarioInvertido() {
        assertThatThrownBy(() -> service.consultar(request(LocalTime.of(12, 0), LocalTime.of(10, 0), true)))
                .isInstanceOf(SolicitudInvalidaException.class);
    }

    @Test
    void usaLaUbicacionEnviada() {
        var request = new ConsultaClimaRequest(1L, MANANA, LocalTime.of(10, 0), LocalTime.of(11, 0), true,
                16.85, -99.88, "Acapulco");
        when(proveedor.pronosticoPorHora(16.85, -99.88, MANANA, ZONA)).thenReturn(List.of(hora(10, 30, 0, 0, 5)));

        assertThat(service.consultar(request).consulta().ciudad()).isEqualTo("Acapulco");
    }

    @Test
    void exigeLatitudYLongitudJuntas() {
        var request = new ConsultaClimaRequest(1L, MANANA, LocalTime.of(10, 0), LocalTime.of(11, 0), true,
                16.85, null, null);

        assertThatThrownBy(() -> service.consultar(request)).isInstanceOf(SolicitudInvalidaException.class);
    }

    @Test
    void rechazaEventoInexistente() {
        when(eventosClient.buscar(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true)))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void rechazaEventoDadoDeBaja() {
        when(eventosClient.buscar(1L)).thenReturn(Optional.of(evento(true, "PROGRAMADO", 0)));

        assertThatThrownBy(() -> service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true)))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void rechazaEventoCanceladoOFinalizado() {
        when(eventosClient.buscar(1L)).thenReturn(Optional.of(evento(true, "CANCELADO", 1)),
                Optional.of(evento(true, "FINALIZADO", 1)));

        assertThatThrownBy(() -> service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true)))
                .isInstanceOf(ConflictoException.class);
        assertThatThrownBy(() -> service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true)))
                .isInstanceOf(ConflictoException.class);
        verify(proveedor, never()).pronosticoPorHora(anyDouble(), anyDouble(), any(), any());
    }

    @Test
    void rechazaEsAlAireLibreDistintoAlDelEvento() {
        when(eventosClient.buscar(1L)).thenReturn(Optional.of(evento(false, "PROGRAMADO", 1)));

        assertThatThrownBy(() -> service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true)))
                .isInstanceOf(ConflictoException.class)
                .hasMessageContaining("esAlAireLibre");
    }

    @Test
    void reportaMsEventosNoDisponible() {
        when(eventosClient.buscar(1L)).thenThrow(mock(FeignException.class));

        assertThatThrownBy(() -> service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true)))
                .isInstanceOf(ServicioNoDisponibleException.class);
    }

    @Test
    void conRiesgoMarcaEnRiesgoAlEventoProgramado() {
        when(proveedor.pronosticoPorHora(17.553, -99.504, MANANA, ZONA)).thenReturn(List.of(hora(10, 20, 90, 61, 5)));

        service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true));

        verify(eventosClient).marcarEnRiesgo(1L);
    }

    @Test
    void sinRiesgoNoCambiaElEvento() {
        when(proveedor.pronosticoPorHora(17.553, -99.504, MANANA, ZONA)).thenReturn(List.of(hora(10, 20, 10, 1, 5)));

        service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true));

        verify(eventosClient, never()).marcarEnRiesgo(anyLong());
    }

    @Test
    void noVuelveAMarcarUnEventoEnRiesgoNiUnoQueElOrganizadorMantuvo() {
        when(eventosClient.buscar(1L)).thenReturn(Optional.of(evento(true, "EN_RIESGO", 1)),
                Optional.of(evento(true, "MANTENIDO", 1)));
        when(proveedor.pronosticoPorHora(17.553, -99.504, MANANA, ZONA)).thenReturn(List.of(hora(10, 20, 90, 61, 5)));

        service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true));
        service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true));

        verify(eventosClient, never()).marcarEnRiesgo(anyLong());
    }

    @Test
    void siNoSePuedeMarcarElEventoLaConsultaSeConserva() {
        when(proveedor.pronosticoPorHora(17.553, -99.504, MANANA, ZONA)).thenReturn(List.of(hora(10, 20, 90, 61, 5)));
        doThrow(mock(FeignException.class)).when(eventosClient).marcarEnRiesgo(1L);

        ResultadoConsulta resultado = service.consultar(request(LocalTime.of(10, 0), LocalTime.of(11, 0), true));

        assertThat(resultado.consulta().alertaRiesgo()).isTrue();
        verify(repository).save(any(ConsultaClima.class));
    }

    private static EventoRemoto evento(boolean alAireLibre, String estado, int estatus) {
        return new EventoRemoto(1L, alAireLibre, estado, estatus);
    }

    private static ConsultaClimaRequest request(LocalTime inicio, LocalTime fin, boolean alAireLibre) {
        return new ConsultaClimaRequest(1L, MANANA, inicio, fin, alAireLibre, null, null, null);
    }

    private static PronosticoHora hora(int h, double temperatura, int lluvia, int codigo, double viento) {
        return new PronosticoHora(MANANA.atTime(h, 0), temperatura, lluvia, codigo, viento);
    }
}
