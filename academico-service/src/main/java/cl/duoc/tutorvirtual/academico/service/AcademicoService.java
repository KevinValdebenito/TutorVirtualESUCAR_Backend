package cl.duoc.tutorvirtual.academico.service;

import cl.duoc.tutorvirtual.academico.dto.AvanceRequest;
import cl.duoc.tutorvirtual.academico.dto.FaqRequest;
import cl.duoc.tutorvirtual.academico.dto.HitoRequest;
import cl.duoc.tutorvirtual.academico.exception.AccesoDenegadoException;
import cl.duoc.tutorvirtual.academico.exception.RecursoNoEncontradoException;
import cl.duoc.tutorvirtual.academico.exception.ReglaNegocioException;
import cl.duoc.tutorvirtual.academico.model.Avance;
import cl.duoc.tutorvirtual.academico.model.EstadoHito;
import cl.duoc.tutorvirtual.academico.model.Hito;
import cl.duoc.tutorvirtual.academico.model.PreguntaFrecuente;
import cl.duoc.tutorvirtual.academico.repository.AvanceRepository;
import cl.duoc.tutorvirtual.academico.repository.HitoRepository;
import cl.duoc.tutorvirtual.academico.repository.PreguntaFrecuenteRepository;
import cl.duoc.tutorvirtual.academico.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AcademicoService {

    private static final DateTimeFormatter FORMATO_FECHA_ESTRICTO =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final HitoRepository hitoRepository;
    private final AvanceRepository avanceRepository;
    private final PreguntaFrecuenteRepository faqRepository;

    // ==================== HITOS ====================

    @Transactional(readOnly = true)
    public List<Hito> listarHitos(EstadoHito estado) {
        return (estado == null)
                ? hitoRepository.findAllByOrderByIdAsc()
                : hitoRepository.findByEstadoOrderByIdAsc(estado);
    }

    @Transactional(readOnly = true)
    public Hito obtenerHito(Long id) {
        return hitoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Hito con ID " + id + " no encontrado."));
    }

    @Transactional
    public Hito crearHito(HitoRequest request) {
        String fechaValidada = validarFechaEstricta(request.fechaLimite(), "fechaLimite");

        Hito hito = Hito.builder()
                .titulo(request.titulo().trim())
                .descripcion(request.descripcion().trim())
                .formatoRequerido(valorODefecto(request.formatoRequerido(),
                        "Documento Word / PDF según norma institucional ESUCAR y APA 7"))
                .fechaLimite(fechaValidada)
                .estado(request.estado() != null ? request.estado() : EstadoHito.POR_INICIAR)
                .porcentajeAvance(request.porcentajeAvance() != null ? request.porcentajeAvance() : 0)
                .ponderacion(valorODefecto(request.ponderacion(), "20%"))
                .asignatura(valorODefecto(request.asignatura(), "Trabajo de Título II"))
                .comentariosDocente(request.comentariosDocente() != null ? request.comentariosDocente().trim() : "")
                .criteriosEvaluacion(request.criteriosEvaluacion() != null ? request.criteriosEvaluacion().trim() : "")
                .build();
        return hitoRepository.save(hito);
    }

    @Transactional
    public Hito actualizarHito(Long id, HitoRequest request) {
        Hito hito = obtenerHito(id);
        String fechaValidada = validarFechaEstricta(request.fechaLimite(), "fechaLimite");

        hito.setTitulo(request.titulo().trim());
        hito.setDescripcion(request.descripcion().trim());
        if (request.formatoRequerido() != null && !request.formatoRequerido().isBlank()) {
            hito.setFormatoRequerido(request.formatoRequerido().trim());
        }
        hito.setFechaLimite(fechaValidada);
        if (request.estado() != null) {
            hito.setEstado(request.estado());
        }
        if (request.porcentajeAvance() != null) {
            hito.setPorcentajeAvance(request.porcentajeAvance());
        }
        if (request.ponderacion() != null && !request.ponderacion().isBlank()) {
            hito.setPonderacion(request.ponderacion().trim());
        }
        if (request.asignatura() != null && !request.asignatura().isBlank()) {
            hito.setAsignatura(request.asignatura().trim());
        }
        if (request.comentariosDocente() != null) {
            hito.setComentariosDocente(request.comentariosDocente().trim());
        }
        if (request.criteriosEvaluacion() != null) {
            hito.setCriteriosEvaluacion(request.criteriosEvaluacion().trim());
        }
        return hitoRepository.save(hito);
    }

    @Transactional
    public void eliminarHito(Long id) {
        if (!hitoRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("Hito con ID " + id + " no encontrado.");
        }
        avanceRepository.deleteByHitoId(id);
        hitoRepository.deleteById(id);
    }

    // ==================== AVANCES ====================

    @Transactional(readOnly = true)
    public List<Avance> listarAvances(Long hitoId, JwtUtil.JwtClaims solicitante) {
        boolean esEstudiante = "ESTUDIANTE".equals(solicitante.rol());
        if (esEstudiante) {
            return (hitoId == null)
                    ? avanceRepository.findByAutorEmailIgnoreCaseOrderByIdDesc(solicitante.email())
                    : avanceRepository.findByHitoIdAndAutorEmailIgnoreCaseOrderByIdDesc(hitoId, solicitante.email());
        }
        return (hitoId == null)
                ? avanceRepository.findAllByOrderByIdDesc()
                : avanceRepository.findByHitoIdOrderByIdDesc(hitoId);
    }

    @Transactional(readOnly = true)
    public Avance obtenerAvance(Long id, JwtUtil.JwtClaims solicitante) {
        Avance avance = avanceRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Avance con ID " + id + " no encontrado."));
        if ("ESTUDIANTE".equals(solicitante.rol())
                && (avance.getAutorEmail() == null
                || !avance.getAutorEmail().equalsIgnoreCase(solicitante.email()))) {
            throw new AccesoDenegadoException("Solo puedes consultar tus propios avances.");
        }
        return avance;
    }

    @Transactional
    public Avance crearAvance(AvanceRequest request, JwtUtil.JwtClaims autor) {
        if (!hitoRepository.existsById(request.hitoId())) {
            throw new RecursoNoEncontradoException("No existe un hito con ID " + request.hitoId() + ".");
        }

        String fecha = (request.fecha() == null || request.fecha().isBlank())
                ? LocalDate.now().format(FORMATO_FECHA_ESTRICTO)
                : validarFechaEstricta(request.fecha(), "fecha");

        Avance avance = Avance.builder()
                .hitoId(request.hitoId())
                .titulo(request.titulo().trim())
                .descripcion(request.descripcion().trim())
                .fecha(fecha)
                .horasDedicadas(request.horasDedicadas() != null ? request.horasDedicadas() : 1)
                .rutaAdjunto(request.rutaAdjunto())
                .autorEmail(autor.email().trim().toLowerCase())
                .build();
        return avanceRepository.save(avance);
    }

    @Transactional
    public Avance actualizarAvance(Long id, AvanceRequest request, JwtUtil.JwtClaims autor) {
        Avance avance = avanceRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Avance con ID " + id + " no encontrado."));
        verificarPropietarioOAdmin(avance, autor);

        if (!hitoRepository.existsById(request.hitoId())) {
            throw new RecursoNoEncontradoException("No existe un hito con ID " + request.hitoId() + ".");
        }
        avance.setHitoId(request.hitoId());
        avance.setTitulo(request.titulo().trim());
        avance.setDescripcion(request.descripcion().trim());
        if (request.fecha() != null && !request.fecha().isBlank()) {
            avance.setFecha(validarFechaEstricta(request.fecha(), "fecha"));
        }
        if (request.horasDedicadas() != null) {
            avance.setHorasDedicadas(request.horasDedicadas());
        }
        if (request.rutaAdjunto() != null) {
            avance.setRutaAdjunto(request.rutaAdjunto());
        }
        return avanceRepository.save(avance);
    }

    @Transactional
    public void eliminarAvance(Long id, JwtUtil.JwtClaims autor) {
        Avance avance = avanceRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Avance con ID " + id + " no encontrado."));
        verificarPropietarioOAdmin(avance, autor);
        avanceRepository.deleteById(id);
    }

    private void verificarPropietarioOAdmin(Avance avance, JwtUtil.JwtClaims autor) {
        boolean esAdmin = "ADMINISTRADOR".equals(autor.rol());
        boolean esPropietario = avance.getAutorEmail() != null
                && avance.getAutorEmail().equalsIgnoreCase(autor.email());
        if (!esAdmin && !esPropietario) {
            throw new AccesoDenegadoException("Solo puedes modificar o eliminar tus propios avances.");
        }
    }

    // ==================== FAQS ====================

    @Transactional(readOnly = true)
    public List<PreguntaFrecuente> listarFaqs(String categoria, String query) {
        String catFiltro = (categoria == null) ? "" : categoria.trim();
        String textoFiltro = (query == null) ? "" : query.trim().toLowerCase();

        return faqRepository.findAllByOrderByIdAsc().stream()
                .filter(f -> catFiltro.isEmpty()
                        || catFiltro.equalsIgnoreCase("Todas")
                        || f.getCategoria().equalsIgnoreCase(catFiltro))
                .filter(f -> textoFiltro.isEmpty()
                        || f.getPregunta().toLowerCase().contains(textoFiltro)
                        || f.getRespuesta().toLowerCase().contains(textoFiltro)
                        || f.getCategoria().toLowerCase().contains(textoFiltro))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> listarCategoriasFaq() {
        return faqRepository.findDistinctCategorias();
    }

    @Transactional(readOnly = true)
    public PreguntaFrecuente obtenerFaq(Long id) {
        return faqRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pregunta frecuente con ID " + id + " no encontrada."));
    }

    @Transactional
    public PreguntaFrecuente crearFaq(FaqRequest request) {
        PreguntaFrecuente faq = PreguntaFrecuente.builder()
                .categoria(request.categoria().trim())
                .pregunta(request.pregunta().trim())
                .respuesta(request.respuesta().trim())
                .build();
        return faqRepository.save(faq);
    }

    @Transactional
    public PreguntaFrecuente actualizarFaq(Long id, FaqRequest request) {
        PreguntaFrecuente faq = obtenerFaq(id);
        faq.setCategoria(request.categoria().trim());
        faq.setPregunta(request.pregunta().trim());
        faq.setRespuesta(request.respuesta().trim());
        return faqRepository.save(faq);
    }

    @Transactional
    public void eliminarFaq(Long id) {
        if (!faqRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("Pregunta frecuente con ID " + id + " no encontrada.");
        }
        faqRepository.deleteById(id);
    }

    private String validarFechaEstricta(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new ReglaNegocioException("El campo " + campo + " debe tener formato dd/MM/yyyy.");
        }
        String limpia = valor.trim();
        try {
            LocalDate fecha = LocalDate.parse(limpia, FORMATO_FECHA_ESTRICTO);
            return fecha.format(FORMATO_FECHA_ESTRICTO);
        } catch (DateTimeParseException e) {
            throw new ReglaNegocioException(
                    "Fecha inválida en " + campo + " ('" + limpia + "'). Usa una fecha real en formato dd/MM/yyyy.");
        }
    }

    private String valorODefecto(String valor, String defecto) {
        return (valor == null || valor.isBlank()) ? defecto : valor.trim();
    }
}
