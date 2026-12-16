package cl.duoc.tutorvirtual.academico;

import cl.duoc.tutorvirtual.academico.config.AvanceLegacyMigrator;
import cl.duoc.tutorvirtual.academico.model.Avance;
import cl.duoc.tutorvirtual.academico.repository.AvanceRepository;
import cl.duoc.tutorvirtual.academico.security.JwtAuthFilter;
import cl.duoc.tutorvirtual.academico.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class AcademicoServiceApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtAuthFilter jwtAuthFilter;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private AvanceRepository avanceRepository;

    @Autowired
    private AvanceLegacyMigrator avanceLegacyMigrator;

    private MockMvc mockMvc;
    private String tokenEstudiante;
    private String tokenOtroEstudiante;
    private String tokenProfesor;
    private String tokenCoordinador;
    private String tokenAdmin;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthFilter)
                .build();
        tokenEstudiante = jwtUtil.generarTokenParaPruebas(1L, "rodrigo.morales@esucar.cl", "ESTUDIANTE", 3600);
        tokenOtroEstudiante = jwtUtil.generarTokenParaPruebas(99L, "otro.alumno@esucar.cl", "ESTUDIANTE", 3600);
        tokenProfesor = jwtUtil.generarTokenParaPruebas(2L, "nelson.melo@esucar.cl", "PROFESOR_GUIA", 3600);
        tokenCoordinador = jwtUtil.generarTokenParaPruebas(3L, "claudia.fuentes@esucar.cl", "COORDINADOR", 3600);
        tokenAdmin = jwtUtil.generarTokenParaPruebas(4L, "admin@esucar.cl", "ADMINISTRADOR", 3600);
    }

    @Test
    void autenticacionJwtYControlDeRolesEnRutas() throws Exception {
        // Health es público
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("academico-service"));

        // Sin token o token inválido -> 401
        mockMvc.perform(get("/api/hitos")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/hitos").header("Authorization", "Bearer malo.token.jwt"))
                .andExpect(status().isUnauthorized());

        // Estudiante no puede crear/actualizar hitos ni gestionar FAQs -> 403
        mockMvc.perform(post("/api/hitos")
                        .header("Authorization", "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"X\",\"descripcion\":\"Y\",\"fechaLimite\":\"10/10/2026\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/hitos/1")
                        .header("Authorization", "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"X\",\"descripcion\":\"Y\",\"fechaLimite\":\"10/10/2026\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/faqs")
                        .header("Authorization", "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoria\":\"Norma APA\",\"pregunta\":\"P\",\"respuesta\":\"R\"}"))
                .andExpect(status().isForbidden());

        // Profesor Guía no puede crear/eliminar hitos ni registrar avances -> 403
        mockMvc.perform(post("/api/hitos")
                        .header("Authorization", "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"X\",\"descripcion\":\"Y\",\"fechaLimite\":\"10/10/2026\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/avances")
                        .header("Authorization", "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hitoId\":1,\"titulo\":\"T\",\"descripcion\":\"D\",\"horasDedicadas\":2}"))
                .andExpect(status().isForbidden());

        // Validación directa de token nulo, expirado, emisor inválido y audiencia inválida
        assertNull(jwtUtil.validarToken(null));
        assertNull(jwtUtil.validarToken(jwtUtil.generarTokenParaPruebas(1L, "a@esucar.cl", "ESTUDIANTE", -10)));
        assertNull(jwtUtil.validarToken(
                jwtUtil.generarTokenPersonalizado(1L, "a@esucar.cl", "ESTUDIANTE", "otro-emisor", "tutorvirtual-esucar-api", 3600)));
        assertNull(jwtUtil.validarToken(
                jwtUtil.generarTokenPersonalizado(1L, "a@esucar.cl", "ESTUDIANTE", "tutorvirtual-esucar-usuarios", "otra-audiencia", 3600)));
    }

    @Test
    void datosInicialesEsucarYConsultasConFiltros() throws Exception {
        mockMvc.perform(get("/api/hitos").header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))));

        mockMvc.perform(get("/api/hitos").param("estado", "EN_DESARROLLO")
                        .header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(get("/api/avances").header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));

        mockMvc.perform(get("/api/faqs").param("categoria", "Norma APA").param("q", "Turnitin")
                        .header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/faqs/categorias").header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItem("Norma APA")));
    }

    @Test
    void validacionEstrictaDeFechasYErroresNotFound() throws Exception {
        // Fecha imposible (31/02/2026) -> 400 Bad Request
        mockMvc.perform(post("/api/hitos")
                        .header("Authorization", "Bearer " + tokenCoordinador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "Hito fecha imposible",
                                  "descripcion": "Debe rechazarse por fecha inválida",
                                  "fechaLimite": "31/02/2026"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("Fecha inválida")));

        // Fecha con formato incorrecto -> 400 Bad Request
        mockMvc.perform(post("/api/hitos")
                        .header("Authorization", "Bearer " + tokenCoordinador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "Hito formato ISO",
                                  "descripcion": "Debe rechazarse",
                                  "fechaLimite": "2026-09-15"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Avance con horas 0 -> 400
        mockMvc.perform(post("/api/avances")
                        .header("Authorization", "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hitoId\":1,\"titulo\":\"T\",\"descripcion\":\"D\",\"horasDedicadas\":0}"))
                .andExpect(status().isBadRequest());

        // Avance hacia hito inexistente -> 404
        mockMvc.perform(post("/api/avances")
                        .header("Authorization", "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hitoId\":99999,\"titulo\":\"T\",\"descripcion\":\"D\",\"horasDedicadas\":2}"))
                .andExpect(status().isNotFound());

        // Not found y JSON mal formado
        mockMvc.perform(get("/api/hitos/99999").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/hitos/99999").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/avances/99999").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/faqs/99999").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/faqs/99999").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/hitos")
                        .header("Authorization", "Bearer " + tokenCoordinador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{mal-json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crudDeHitosYAvancesConIdentidadAutenticada() throws Exception {
        // 1. Coordinador crea hito con fecha válida
        MvcResult hitoRes = mockMvc.perform(post("/api/hitos")
                        .header("Authorization", "Bearer " + tokenCoordinador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "Hito Prueba: Validación de Instrumento",
                                  "descripcion": "Revisión por juicio de expertos ESUCAR",
                                  "fechaLimite": "15/09/2026",
                                  "estado": "EN_DESARROLLO",
                                  "porcentajeAvance": 50
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String hitoId = hitoRes.getResponse().getContentAsString()
                .replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");

        // 2. Profesor Guía evalúa y aprueba el hito (PUT)
        mockMvc.perform(put("/api/hitos/" + hitoId)
                        .header("Authorization", "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "Hito Prueba: Validación Aprobada",
                                  "descripcion": "Instrumento validado por 3 jueces",
                                  "formatoRequerido": "PDF APA 7",
                                  "fechaLimite": "18/09/2026",
                                  "estado": "APROBADO",
                                  "porcentajeAvance": 100,
                                  "comentariosDocente": "Excelente instrumento."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADO"));

        // 3. Estudiante registra avance: autorUsuarioId y autorEmail provienen del JWT autenticado
        MvcResult avanceRes = mockMvc.perform(post("/api/avances")
                        .header("Authorization", "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "hitoId": %s,
                                  "titulo": "Aplicación prueba piloto",
                                  "descripcion": "Se aplicó encuesta piloto a 10 funcionarios.",
                                  "horasDedicadas": 3
                                }
                                """.formatted(hitoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.autorUsuarioId").value(1))
                .andExpect(jsonPath("$.autorEmail").value("rodrigo.morales@esucar.cl"))
                .andReturn();

        String avanceId = avanceRes.getResponse().getContentAsString()
                .replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");

        // Incluso si el mismo usuario (uid=1) cambia su correo electrónico, conserva propiedad sobre su avance
        String tokenEstudianteNuevoCorreo = jwtUtil.generarTokenParaPruebas(1L, "rodrigo.nuevo@esucar.cl", "ESTUDIANTE", 3600);
        mockMvc.perform(get("/api/avances/" + avanceId)
                        .header("Authorization", "Bearer " + tokenEstudianteNuevoCorreo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.autorUsuarioId").value(1));

        // 4. Otro estudiante NO puede leer, modificar ni eliminar el avance ajeno -> 403; listado solo muestra los propios
        mockMvc.perform(get("/api/avances/" + avanceId)
                        .header("Authorization", "Bearer " + tokenOtroEstudiante))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/avances").param("hitoId", hitoId)
                        .header("Authorization", "Bearer " + tokenOtroEstudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Profesor Guía SÍ puede listar y consultar avances para supervisión
        mockMvc.perform(get("/api/avances").param("hitoId", hitoId)
                        .header("Authorization", "Bearer " + tokenProfesor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/avances/" + avanceId)
                        .header("Authorization", "Bearer " + tokenProfesor))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/avances/" + avanceId)
                        .header("Authorization", "Bearer " + tokenOtroEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "hitoId": %s,
                                  "titulo": "Intento ajeno",
                                  "descripcion": "Debe ser bloqueado",
                                  "horasDedicadas": 2
                                }
                                """.formatted(hitoId)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/avances/" + avanceId)
                        .header("Authorization", "Bearer " + tokenOtroEstudiante))
                .andExpect(status().isForbidden());

        // 5. Propietario actualiza y elimina su avance, Coordinador elimina hito
        mockMvc.perform(put("/api/avances/" + avanceId)
                        .header("Authorization", "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "hitoId": %s,
                                  "titulo": "Prueba piloto completada",
                                  "descripcion": "Encuesta validada y tabulada.",
                                  "fecha": "16/09/2026",
                                  "horasDedicadas": 5
                                }
                                """.formatted(hitoId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horasDedicadas").value(5));

        mockMvc.perform(delete("/api/avances/" + avanceId)
                        .header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/hitos/" + hitoId)
                        .header("Authorization", "Bearer " + tokenCoordinador))
                .andExpect(status().isNoContent());
    }

    @Test
    void crudCompletoDeFaqsPorProfesorGuia() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/faqs")
                        .header("Authorization", "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoria": "Defensa y Entregas",
                                  "pregunta": "¿Cuántas veces se recomienda ensayar la defensa?",
                                  "respuesta": "Se recomienda ensayar al menos 4 veces para controlar los 20-25 minutos."
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String faqId = created.getResponse().getContentAsString()
                .replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");

        mockMvc.perform(get("/api/faqs/" + faqId)
                        .header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/faqs/" + faqId)
                        .header("Authorization", "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoria": "Defensa y Entregas",
                                  "pregunta": "¿Cuántas veces debo ensayar la defensa solemne?",
                                  "respuesta": "Al menos 4 ensayos cronometrados de 20 a 25 minutos."
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/faqs/" + faqId)
                        .header("Authorization", "Bearer " + tokenProfesor))
                .andExpect(status().isNoContent());
    }

    @Test
    void avanceLegadoSinPropietarioQuedaOcultoParaEstudiantesYVisibleParaSupervision() throws Exception {
        Avance legado = avanceRepository.save(Avance.builder()
                .hitoId(1L)
                .autorUsuarioId(null)
                .titulo("Avance legado externo")
                .descripcion("Creado por otro correo antes de agregar autor_usuario_id")
                .fecha("10/04/2026")
                .horasDedicadas(2)
                .autorEmail("cabo.externo@esucar.cl")
                .build());

        assertEquals(1, avanceLegacyMigrator.auditarAvancesPendientes());

        // Ningún estudiante puede leer por ID ni ver en listado un avance pendiente de asignación
        mockMvc.perform(get("/api/avances/" + legado.getId())
                        .header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/avances")
                        .header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", not(hasItem(legado.getId().intValue()))));

        // Profesor Guía sí puede verlo para supervisión
        mockMvc.perform(get("/api/avances/" + legado.getId())
                        .header("Authorization", "Bearer " + tokenProfesor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.autorUsuarioId").value(nullValue()));

        avanceRepository.deleteById(legado.getId());
    }
}
