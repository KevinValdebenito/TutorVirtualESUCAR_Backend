package cl.duoc.tutorvirtual.usuarios;

import cl.duoc.tutorvirtual.usuarios.model.Usuario;
import cl.duoc.tutorvirtual.usuarios.repository.UsuarioRepository;
import cl.duoc.tutorvirtual.usuarios.security.JwtAuthFilter;
import cl.duoc.tutorvirtual.usuarios.security.JwtUtil;
import cl.duoc.tutorvirtual.usuarios.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class UsuariosServiceApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtAuthFilter jwtAuthFilter;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthFilter)
                .build();
    }

    private String obtenerToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyString())))
                .andReturn();
        return res.getResponse().getContentAsString()
                .replaceAll(".*\"token\"\\s*:\\s*\"([^\"]+)\".*", "$1");
    }

    @Test
    void healthYRolesPublicosOperativos() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("usuarios-service"));

        mockMvc.perform(get("/api/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].codigo", containsInAnyOrder(
                        "ESTUDIANTE", "PROFESOR_GUIA", "COORDINADOR", "ADMINISTRADOR")));
    }

    @Test
    void rutasProtegidasExigenTokenYRespetanRoles() throws Exception {
        mockMvc.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/usuarios").header("Authorization", "Bearer token.falso.invalido"))
                .andExpect(status().isUnauthorized());

        String tokenEstudiante = obtenerToken("rodrigo.morales@esucar.cl", "Esucar2026!");
        String tokenAdmin = obtenerToken("admin@esucar.cl", "Admin2026!");

        mockMvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Test","rut":"21.111.111-1","email":"t@esucar.cl","password":"Password123"}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/usuarios/2").header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/usuarios/2").header("Authorization", "Bearer " + tokenEstudiante))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/usuarios/2")
                        .header("Authorization", "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Hack\"}"))
                .andExpect(status().isForbidden());

        // Estudiante edita su perfil pero no puede escalarse a ADMINISTRADOR
        mockMvc.perform(put("/api/usuarios/1")
                        .header("Authorization", "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"direccion\":\"Av. Macul 2601\",\"rol\":\"ADMINISTRADOR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direccion").value("Av. Macul 2601"))
                .andExpect(jsonPath("$.rol").value("ESTUDIANTE"));

        mockMvc.perform(get("/api/usuarios").param("rol", "PROFESOR_GUIA")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void registroPublicoSiempreAsignaRolEstudiante() throws Exception {
        String tokenAdmin = obtenerToken("admin@esucar.cl", "Admin2026!");

        MvcResult creado = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Cabo 2° Diego Silva",
                                  "rut": "20.333.444-5",
                                  "email": "diego.silva@esucar.cl",
                                  "password": "ClaveSegura123",
                                  "rol": "ADMINISTRADOR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("ESTUDIANTE"))
                .andReturn();

        String id = creado.getResponse().getContentAsString()
                .replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");

        mockMvc.perform(delete("/api/usuarios/" + id)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());
    }

    @Test
    void loginFallidoYValidacionesDeEntrada() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rodrigo.morales@esucar.cl\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"rut\":\"\",\"email\":\"malo\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.email").exists());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Dup\",\"rut\":\"20.111.222-3\",\"email\":\"rodrigo.morales@esucar.cl\",\"password\":\"Password123\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{json-invalido"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recuperacionAntiEnumeracionHashCooldownEIntentos() throws Exception {
        // Correo inexistente NO revela existencia (responde 200 neutro sin código)
        mockMvc.perform(post("/api/auth/recover")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"inexistente@esucar.cl\",\"rut\":\"11.222.333-4\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoTemporal").value(nullValue()));

        String tokenAdmin = obtenerToken("admin@esucar.cl", "Admin2026!");
        MvcResult creado = mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Prof. Ana Torres",
                                  "rut": "19.876.543-2",
                                  "grado": "Docente Guía",
                                  "email": "ana.torres@esucar.cl",
                                  "password": "ClaveInicial123",
                                  "rol": "PROFESOR_GUIA"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String idStr = creado.getResponse().getContentAsString()
                .replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");

        // 1. Solicitud válida devuelve código demo con aviso explícito y almacena HASH en BD
        MvcResult rec1 = mockMvc.perform(post("/api/auth/recover")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana.torres@esucar.cl\",\"rut\":\"19.876.543-2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoTemporal", matchesPattern("\\d{6}")))
                .andExpect(jsonPath("$.avisoModoEvaluacion", containsString("evaluación académica")))
                .andReturn();
        String codigo1 = rec1.getResponse().getContentAsString()
                .replaceAll(".*\"codigoTemporal\"\\s*:\\s*\"(\\d{6})\".*", "$1");

        Usuario u = usuarioRepository.findByEmailIgnoreCase("ana.torres@esucar.cl").orElseThrow();
        assertNotNull(u.getCodigoRecuperacionHash());
        assertTrue(u.getCodigoRecuperacionHash().startsWith("pbkdf2$120000$"));
        assertNotEquals(codigo1, u.getCodigoRecuperacionHash());

        // 2. Segunda solicitud inmediata bloqueada por cooldown (429 Too Many Requests)
        mockMvc.perform(post("/api/auth/recover")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana.torres@esucar.cl\",\"rut\":\"19.876.543-2\"}"))
                .andExpect(status().isTooManyRequests());

        // 3. Superar máximo de intentos (3 en perfil de prueba) invalida el código
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/auth/reset-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"ana.torres@esucar.cl\",\"codigoRecuperacion\":\"000000\",\"nuevaPassword\":\"NuevaClave2026!\"}"))
                    .andExpect(status().isBadRequest());
        }
        // Incluso con el código original, ya fue invalidado
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ana.torres@esucar.cl","codigoRecuperacion":"%s","nuevaPassword":"NuevaClave2026!"}
                                """.formatted(codigo1)))
                .andExpect(status().isBadRequest());

        // 4. Simular paso del cooldown y probar expiración
        u = usuarioRepository.findByEmailIgnoreCase("ana.torres@esucar.cl").orElseThrow();
        u.setUltimaSolicitudRecuperacion(LocalDateTime.now().minusMinutes(5));
        usuarioRepository.save(u);

        MvcResult rec2 = mockMvc.perform(post("/api/auth/recover")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana.torres@esucar.cl\",\"rut\":\"19.876.543-2\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String codigo2 = rec2.getResponse().getContentAsString()
                .replaceAll(".*\"codigoTemporal\"\\s*:\\s*\"(\\d{6})\".*", "$1");

        u = usuarioRepository.findByEmailIgnoreCase("ana.torres@esucar.cl").orElseThrow();
        u.setCodigoRecuperacionExpiraEn(LocalDateTime.now().minusMinutes(1));
        u.setUltimaSolicitudRecuperacion(LocalDateTime.now().minusMinutes(5));
        usuarioRepository.save(u);

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ana.torres@esucar.cl","codigoRecuperacion":"%s","nuevaPassword":"NuevaClave2026!"}
                                """.formatted(codigo2)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("expirado")));

        // 5. Recuperación vigente exitosa + login con nueva clave
        MvcResult rec3 = mockMvc.perform(post("/api/auth/recover")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana.torres@esucar.cl\",\"rut\":\"19.876.543-2\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String codigo3 = rec3.getResponse().getContentAsString()
                .replaceAll(".*\"codigoTemporal\"\\s*:\\s*\"(\\d{6})\".*", "$1");

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ana.torres@esucar.cl","codigoRecuperacion":"%s","nuevaPassword":"NuevaClave2026!"}
                                """.formatted(codigo3)))
                .andExpect(status().isOk());

        obtenerToken("ana.torres@esucar.cl", "NuevaClave2026!");

        // Admin elimina usuario
        mockMvc.perform(delete("/api/usuarios/" + idStr)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/usuarios/" + idStr)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound());
    }

    @Test
    void passwordUtilPbkdf2YJwtUtilNimbusValidanCorrectamente() {
        String hash = PasswordUtil.hash("Secreto2026!");
        assertTrue(hash.startsWith("pbkdf2$120000$"));
        assertTrue(PasswordUtil.matches("Secreto2026!", hash));
        assertFalse(PasswordUtil.matches("OtraClave", hash));
        assertFalse(PasswordUtil.matches(null, hash));
        assertFalse(PasswordUtil.matches("Secreto2026!", "formato-invalido"));
        assertNull(jwtUtil.validarToken(null));
        assertNull(jwtUtil.validarToken("solo.dos"));
    }
}
