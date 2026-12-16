package cl.duoc.tutorvirtual.academico;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class AcademicoServiceApplicationTests {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void healthYDatosInicialesEsucarCargadosCorrectamente() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("academico-service"))
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/hitos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))));

        mockMvc.perform(get("/api/hitos").param("estado", "EN_DESARROLLO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(get("/api/avances"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));

        mockMvc.perform(get("/api/faqs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(10))));

        mockMvc.perform(get("/api/faqs").param("categoria", "Norma APA").param("q", "Turnitin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/faqs/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItem("Norma APA")));
    }

    @Test
    void validacionesYErroresNotFoundEnHitosAvancesYFaqs() throws Exception {
        // Hito con datos inválidos (porcentaje > 100 y campos vacíos)
        mockMvc.perform(post("/api/hitos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "",
                                  "descripcion": "",
                                  "fechaLimite": "",
                                  "porcentajeAvance": 150
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.titulo").exists())
                .andExpect(jsonPath("$.detalles.porcentajeAvance").exists());

        // Avance sin autorEmail válido
        mockMvc.perform(post("/api/avances")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "hitoId": 1,
                                  "titulo": "Avance sin correo",
                                  "descripcion": "Debe fallar validación",
                                  "horasDedicadas": 0,
                                  "autorEmail": "no-es-correo"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.autorEmail").exists())
                .andExpect(jsonPath("$.detalles.horasDedicadas").exists());

        // Avance hacia un hito inexistente (404)
        mockMvc.perform(post("/api/avances")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "hitoId": 99999,
                                  "titulo": "Avance huérfano",
                                  "descripcion": "Hito no existe",
                                  "horasDedicadas": 2,
                                  "autorEmail": "rodrigo.morales@esucar.cl"
                                }
                                """))
                .andExpect(status().isNotFound());

        // FAQ con campos vacíos (400) y consultas 404
        mockMvc.perform(post("/api/faqs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoria":"","pregunta":"","respuesta":""}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/hitos/99999")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/hitos/99999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/avances/99999")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/avances/99999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/faqs/99999")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/faqs/99999")).andExpect(status().isNotFound());

        // JSON mal formado
        mockMvc.perform(post("/api/hitos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalido"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crudCompletoDeHitosYAvances() throws Exception {
        // 1. Crear hito (POST)
        MvcResult hitoRes = mockMvc.perform(post("/api/hitos")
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
                .andExpect(jsonPath("$.estado").value("EN_DESARROLLO"))
                .andReturn();

        String hitoId = hitoRes.getResponse().getContentAsString()
                .replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");

        // 2. Actualizar hito (PUT)
        mockMvc.perform(put("/api/hitos/" + hitoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "Hito Prueba: Validación Aprobada",
                                  "descripcion": "Instrumento validado por 3 jueces",
                                  "formatoRequerido": "PDF APA 7",
                                  "fechaLimite": "18/09/2026",
                                  "estado": "APROBADO",
                                  "porcentajeAvance": 100,
                                  "ponderacion": "25%",
                                  "asignatura": "Trabajo de Título II",
                                  "comentariosDocente": "Excelente instrumento.",
                                  "criteriosEvaluacion": "Validación de expertos completada"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADO"))
                .andExpect(jsonPath("$.porcentajeAvance").value(100));

        // 3. Crear avance asociado (POST)
        MvcResult avanceRes = mockMvc.perform(post("/api/avances")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "hitoId": %s,
                                  "titulo": "Aplicación prueba piloto",
                                  "descripcion": "Se aplicó encuesta piloto a 10 funcionarios.",
                                  "horasDedicadas": 3,
                                  "autorEmail": "rodrigo.morales@esucar.cl"
                                }
                                """.formatted(hitoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hitoId").value(Long.parseLong(hitoId)))
                .andReturn();

        String avanceId = avanceRes.getResponse().getContentAsString()
                .replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");

        // 4. Consultar avances filtrados y actualizar avance (GET + PUT)
        mockMvc.perform(get("/api/avances").param("hitoId", hitoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(put("/api/avances/" + avanceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "hitoId": %s,
                                  "titulo": "Prueba piloto completada",
                                  "descripcion": "Encuesta validada y tabulada.",
                                  "fecha": "16/09/2026",
                                  "horasDedicadas": 5,
                                  "autorEmail": "rodrigo.morales@esucar.cl"
                                }
                                """.formatted(hitoId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horasDedicadas").value(5));

        // 5. Eliminar avance y luego hito (DELETE)
        mockMvc.perform(delete("/api/avances/" + avanceId))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/hitos/" + hitoId))
                .andExpect(status().isNoContent());
    }

    @Test
    void crudCompletoDeFaqs() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/faqs")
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

        mockMvc.perform(get("/api/faqs/" + faqId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoria").value("Defensa y Entregas"));

        mockMvc.perform(put("/api/faqs/" + faqId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoria": "Defensa y Entregas",
                                  "pregunta": "¿Cuántas veces debo ensayar la defensa solemne?",
                                  "respuesta": "Al menos 4 ensayos cronometrados de 20 a 25 minutos."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pregunta").value("¿Cuántas veces debo ensayar la defensa solemne?"));

        mockMvc.perform(delete("/api/faqs/" + faqId))
                .andExpect(status().isNoContent());
    }
}
