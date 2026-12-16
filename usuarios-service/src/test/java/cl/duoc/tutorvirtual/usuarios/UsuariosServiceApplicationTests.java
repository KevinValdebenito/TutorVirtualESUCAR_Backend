package cl.duoc.tutorvirtual.usuarios;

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
class UsuariosServiceApplicationTests {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void listarRolesRetornaCuatroRolesInstitucionales() throws Exception {
        mockMvc.perform(get("/api/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].codigo", containsInAnyOrder(
                        "ESTUDIANTE", "PROFESOR_GUIA", "COORDINADOR", "ADMINISTRADOR")));
    }

    @Test
    void loginExitosoYFallido() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"rodrigo.morales@esucar.cl","password":"Esucar2026!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.rol").value("ESTUDIANTE"))
                .andExpect(jsonPath("$.usuario.passwordHash").doesNotExist());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"rodrigo.morales@esucar.cl","password":"incorrecta"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void flujoCompletoCrudYRecuperacionPassword() throws Exception {
        // 1. Registrar nuevo usuario (POST)
        MvcResult creado = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Cabo 1° Ana Torres",
                                  "rut": "19.876.543-2",
                                  "grado": "Cabo 1°",
                                  "email": "ana.torres@esucar.cl",
                                  "password": "ClaveInicial123",
                                  "rol": "ESTUDIANTE",
                                  "asignatura": "Trabajo de Título I"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ana.torres@esucar.cl"))
                .andReturn();

        String bodyCreado = creado.getResponse().getContentAsString();
        String idStr = bodyCreado.replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");

        // 2. Actualizar perfil (PUT)
        mockMvc.perform(put("/api/usuarios/" + idStr)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "direccion": "Av. Grecia 1500, Ñuñoa",
                                  "temaTesis": "Prevención situacional en zonas urbanas"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direccion").value("Av. Grecia 1500, Ñuñoa"));

        // 3. Solicitar recuperación de contraseña
        MvcResult rec = mockMvc.perform(post("/api/auth/recover")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ana.torres@esucar.cl","rut":"19.876.543-2"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoTemporal", matchesPattern("\\d{6}")))
                .andReturn();

        String codigo = rec.getResponse().getContentAsString()
                .replaceAll(".*\"codigoTemporal\"\\s*:\\s*\"(\\d{6})\".*", "$1");

        // 4. Restablecer contraseña
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ana.torres@esucar.cl",
                                  "codigoRecuperacion": "%s",
                                  "nuevaPassword": "NuevaClave2026!"
                                }
                                """.formatted(codigo)))
                .andExpect(status().isOk());

        // 5. Login con nueva contraseña
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ana.torres@esucar.cl","password":"NuevaClave2026!"}
                                """))
                .andExpect(status().isOk());

        // 6. Eliminar usuario (DELETE)
        mockMvc.perform(delete("/api/usuarios/" + idStr))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/usuarios/" + idStr))
                .andExpect(status().isNotFound());
    }
}
