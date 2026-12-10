package mx.edu.itch.eventoitch.clima.service.impl;

import feign.FeignException;
import mx.edu.itch.eventoitch.clima.client.EventoRemoto;
import mx.edu.itch.eventoitch.clima.client.EventosClient;
import mx.edu.itch.eventoitch.clima.client.PronosticoHora;
import mx.edu.itch.eventoitch.clima.client.OpenMeteoClient;
import mx.edu.itch.eventoitch.clima.config.ClimaProperties;
import mx.edu.itch.eventoitch.clima.dto.ConsultaClimaRequest;
import mx.edu.itch.eventoitch.clima.dto.ConsultaClimaResponse;
import mx.edu.itch.eventoitch.clima.entity.ConsultaClima;
import mx.edu.itch.eventoitch.clima.exception.ConflictoException;
import mx.edu.itch.eventoitch.clima.exception.RecursoNoEncontradoException;
import mx.edu.itch.eventoitch.clima.exception.ServicioNoDisponibleException;
import mx.edu.itch.eventoitch.clima.exception.SolicitudInvalidaException;
import mx.edu.itch.eventoitch.clima.mapper.ConsultaClimaMapper;
import mx.edu.itch.eventoitch.clima.repository.ConsultaClimaRepository;
import mx.edu.itch.eventoitch.clima.service.CondicionClimatica;
import mx.edu.itch.eventoitch.clima.service.ConsultaClimaService;
import mx.edu.itch.eventoitch.clima.service.EvaluadorRiesgo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
public class ConsultaClimaServiceImpl implements ConsultaClimaService {

    private static final Logger log = LoggerFactory.getLogger(ConsultaClimaServiceImpl.class);

    private final ConsultaClimaRepository repository;
    private final OpenMeteoClient proveedor;
    private final EventosClient eventosClient;
    private final EvaluadorRiesgo evaluadorRiesgo;
    private final ConsultaClimaMapper mapper;
    private final ClimaProperties properties;
    private final Clock clock;

    public ConsultaClimaServiceImpl(ConsultaClimaRepository repository, OpenMeteoClient proveedor,
                                    EventosClient eventosClient, EvaluadorRiesgo evaluadorRiesgo, ConsultaClimaMapper mapper,
                                    ClimaProperties properties, Clock clock) {
        this.repository = repository;
        this.proveedor = proveedor;
        this.eventosClient = eventosClient;
        this.evaluadorRiesgo = evaluadorRiesgo;
        this.mapper = mapper;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ResultadoConsulta consultar(ConsultaClimaRequest request) {
        validarHorario(request);
        EventoRemoto evento = validarEvento(request);
        Ubicacion ubicacion = resolverUbicacion(request);

        List<ConsultaClima> recientes = repository.buscarRecientes(request.eventoId(), request.fecha(),
                request.horaInicio(), request.horaFin(), ubicacion.latitud(), ubicacion.longitud(),
                request.esAlAireLibre(), Instant.now(clock).minus(properties.cache().vigencia()));
        ResultadoConsulta resultado = recientes.isEmpty()
                ? new ResultadoConsulta(mapper.toResponse(repository.save(
                        construirConsulta(request, ubicacion, horasDelEvento(request, ubicacion)))), true)
                : new ResultadoConsulta(mapper.toResponse(recientes.get(0)), false);
        marcarEventoSiHayRiesgo(evento, resultado.consulta());
        return resultado;
    }

    /**
     * Escenario 3: con alerta, el evento pasa a EN_RIESGO en ms-eventos para que el organizador decida; el
     * clima nunca lo cancela. Si ms-eventos falla, la consulta se conserva: el pronostico ya es valido y la
     * alerta se ve en clima aunque el estado del evento no haya cambiado.
     */
    private void marcarEventoSiHayRiesgo(EventoRemoto evento, ConsultaClimaResponse consulta) {
        if (!consulta.alertaRiesgo() || !evento.admiteMarcarEnRiesgo()) {
            return;
        }
        try {
            eventosClient.marcarEnRiesgo(evento.idEvento());
        } catch (FeignException e) {
            log.warn("No se pudo marcar EN_RIESGO el evento {}: {}", evento.idEvento(), e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ConsultaClimaResponse obtener(Long id) {
        return repository.findById(id).map(mapper::toResponse)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la consulta de clima con id " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public ConsultaClimaResponse obtenerUltima(Long eventoId) {
        return repository.findFirstByEventoIdOrderByFechaConsultaDesc(eventoId).map(mapper::toResponse)
                .orElseThrow(() -> new RecursoNoEncontradoException("El evento " + eventoId + " no tiene consultas de clima"));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConsultaClimaResponse> historial(Long eventoId, Pageable pageable) {
        return repository.findAllByEventoId(eventoId, pageable).map(mapper::toResponse);
    }

    private void validarHorario(ConsultaClimaRequest request) {
        if (!request.horaFin().isAfter(request.horaInicio())) {
            throw new SolicitudInvalidaException("La hora de fin debe ser posterior a la hora de inicio");
        }
        LocalDate hoy = LocalDate.now(clock.withZone(ZoneId.of(properties.proveedor().zonaHoraria())));
        LocalDate limite = hoy.plusDays(properties.proveedor().diasPronostico() - 1L);
        if (request.fecha().isBefore(hoy) || request.fecha().isAfter(limite)) {
            throw new SolicitudInvalidaException("Solo hay pronóstico entre " + hoy + " y " + limite);
        }
    }

    /**
     * Comprueba contra ms-eventos que el evento exista, siga vigente y coincida en si es al aire libre,
     * para no guardar consultas que contradigan al dueño del dato.
     *
     * @throws RecursoNoEncontradoException si el evento no existe o está dado de baja
     * @throws ConflictoException si el evento está cancelado o finalizado, o no coincide {@code esAlAireLibre}
     * @return el evento, para decidir despues si se marca en riesgo
     * @throws ServicioNoDisponibleException si ms-eventos no responde
     */
    private EventoRemoto validarEvento(ConsultaClimaRequest request) {
        EventoRemoto evento = buscarEvento(request.eventoId())
                .filter(e -> !e.estaDadoDeBaja())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el evento con id " + request.eventoId()));
        if (evento.estaCerrado()) {
            throw new ConflictoException("El evento " + request.eventoId() + " está " + evento.estado()
                    + ": no se consulta su clima");
        }
        if (!request.esAlAireLibre().equals(evento.esAlAireLibre())) {
            throw new ConflictoException("esAlAireLibre no coincide con el evento " + request.eventoId()
                    + " (en ms-eventos es " + evento.esAlAireLibre() + ")");
        }
        return evento;
    }

    private Optional<EventoRemoto> buscarEvento(Long eventoId) {
        try {
            return eventosClient.buscar(eventoId);
        } catch (FeignException e) {
            throw new ServicioNoDisponibleException("No se pudo consultar ms-eventos", e);
        }
    }

    private Ubicacion resolverUbicacion(ConsultaClimaRequest request) {
        if (request.latitud() == null && request.longitud() == null) {
            ClimaProperties.Ubicacion porDefecto = properties.ubicacion();
            return new Ubicacion(porDefecto.ciudad(), porDefecto.latitud(), porDefecto.longitud());
        }
        if (request.latitud() == null || request.longitud() == null) {
            throw new SolicitudInvalidaException("Se deben enviar latitud y longitud juntas");
        }
        String ciudad = request.ciudad() == null || request.ciudad().isBlank()
                ? "Ubicación personalizada" : request.ciudad().trim();
        return new Ubicacion(ciudad, request.latitud(), request.longitud());
    }

    /**
     * Horas cuyo intervalo se cruza con el evento: de la hora en punto del inicio hasta antes del fin.
     */
    private List<PronosticoHora> horasDelEvento(ConsultaClimaRequest request, Ubicacion ubicacion) {
        LocalDateTime desde = request.fecha().atTime(request.horaInicio()).truncatedTo(ChronoUnit.HOURS);
        LocalDateTime hasta = request.fecha().atTime(request.horaFin());
        List<PronosticoHora> horas = proveedor.pronosticoPorHora(ubicacion.latitud(), ubicacion.longitud(), request.fecha(),
                        properties.proveedor().zonaHoraria())
                .stream()
                .filter(h -> !h.hora().isBefore(desde) && h.hora().isBefore(hasta))
                .toList();
        if (horas.isEmpty()) {
            throw new SolicitudInvalidaException("El proveedor no tiene pronóstico para ese horario");
        }
        return horas;
    }

    private ConsultaClima construirConsulta(ConsultaClimaRequest request, Ubicacion ubicacion, List<PronosticoHora> horas) {
        double temperatura = horas.stream().mapToDouble(PronosticoHora::temperatura).average().orElseThrow();
        int lluvia = horas.stream().filter(h -> h.probabilidadLluvia() != null)
                .mapToInt(PronosticoHora::probabilidadLluvia).max().orElse(0);
        double viento = horas.stream().mapToDouble(PronosticoHora::velocidadViento).max().orElseThrow();
        int peorCodigo = horas.stream().mapToInt(PronosticoHora::codigoClima).max().orElseThrow();

        ConsultaClima consulta = new ConsultaClima();
        consulta.setEventoId(request.eventoId());
        consulta.setFechaEvento(request.fecha());
        consulta.setHoraInicio(request.horaInicio());
        consulta.setHoraFin(request.horaFin());
        consulta.setEsAlAireLibre(request.esAlAireLibre());
        consulta.setCiudad(ubicacion.ciudad());
        consulta.setLatitud(ubicacion.latitud());
        consulta.setLongitud(ubicacion.longitud());
        consulta.setTemperatura(Math.round(temperatura * 10) / 10.0);
        consulta.setProbabilidadLluvia(lluvia);
        consulta.setCondicionClimatica(CondicionClimatica.describir(peorCodigo));
        consulta.setVelocidadViento(viento);
        consulta.setFechaConsulta(Instant.now(clock));
        consulta.setAlertaRiesgo(!evaluadorRiesgo.motivos(request.esAlAireLibre(), lluvia, viento,
                CondicionClimatica.esTormenta(peorCodigo)).isEmpty());
        return consulta;
    }

    private record Ubicacion(String ciudad, Double latitud, Double longitud) {
    }
}
