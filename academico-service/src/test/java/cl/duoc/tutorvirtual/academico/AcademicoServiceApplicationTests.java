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
    void datosInicialesEsucarCargadosCorrectamente() throws Exception {
        mockMvc.perform(get("/api/hitos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))));

        mockMvc.perform(get("/api/faqs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(10))));

        mockMvc.perform(get("/api/faqs/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItem("Norma APA")));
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
                                  "fechaLimite": "18/09/2026",
                                  "estado": "APROBADO",
                                  "porcentajeAvance": 100,
                                  "comentariosDocente": "Excelente instrumento."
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

        // 4. Eliminar avance y luego hito (DELETE)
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
