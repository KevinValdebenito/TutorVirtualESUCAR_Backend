package cl.duoc.tutorvirtual.usuarios;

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

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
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
    void healthYRolesOperativos() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("usuarios-service"))
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].codigo", containsInAnyOrder(
                        "ESTUDIANTE", "PROFESOR_GUIA", "COORDINADOR", "ADMINISTRADOR")));
    }

    @Test
    void listarUsuariosConYSinFiltroDeRol() throws Exception {
        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))));

        mockMvc.perform(get("/api/usuarios").param("rol", "PROFESOR_GUIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].rol").value("PROFESOR_GUIA"));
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
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"noexiste@esucar.cl","password":"Esucar2026!"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validacionesEntradaYDuplicadosRetornanBadRequest() throws Exception {
        // Correo inválido y contraseña corta
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "",
                                  "rut": "",
                                  "email": "correo-invalido",
                                  "password": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.email").exists())
                .andExpect(jsonPath("$.detalles.password").exists());

        // Correo duplicado
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Duplicado Email",
                                  "rut": "20.111.222-3",
                                  "email": "rodrigo.morales@esucar.cl",
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("correo")));

        // RUT duplicado
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Duplicado Rut",
                                  "rut": "18.345.678-9",
                                  "email": "otro.usuario@esucar.cl",
                                  "password": "Password123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("RUT")));

        // JSON mal formado
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{json-malo"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void erroresDeRecuperacionYRecursosInexistentes() throws Exception {
        // Usuario inexistente en GET y DELETE
        mockMvc.perform(get("/api/usuarios/99999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/usuarios/99999"))
                .andExpect(status().isNotFound());

        // Recuperación con RUT incorrecto
        mockMvc.perform(post("/api/auth/recover")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"rodrigo.morales@esucar.cl","rut":"99.999.999-9"}
                                """))
                .andExpect(status().isBadRequest());

        // Reset con código inválido
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "rodrigo.morales@esucar.cl",
                                  "codigoRecuperacion": "000000",
                                  "nuevaPassword": "NuevaClave2026!"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void flujoCompletoCrudDesactivacionYRecuperacionPassword() throws Exception {
        // 1. Registrar nuevo usuario (POST)
        MvcResult creado = mockMvc.perform(post("/api/usuarios")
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

        String idStr = creado.getResponse().getContentAsString()
                .replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1");

        // 2. Actualizar perfil, rol y desactivar cuenta (PUT)
        mockMvc.perform(put("/api/usuarios/" + idStr)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Cabo 1° Ana Torres M.",
                                  "direccion": "Av. Grecia 1500, Ñuñoa",
                                  "temaTesis": "Prevención situacional en zonas urbanas",
                                  "activo": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direccion").value("Av. Grecia 1500, Ñuñoa"))
                .andExpect(jsonPath("$.activo").value(false));

        // Cuenta desactivada no puede iniciar sesión
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ana.torres@esucar.cl","password":"ClaveInicial123"}
                                """))
                .andExpect(status().isUnauthorized());

        // Reactivar cuenta
        mockMvc.perform(put("/api/usuarios/" + idStr)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"activo": true}
                                """))
                .andExpect(status().isOk());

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

    @Test
    void passwordUtilRechazaEntradasNulasOFormatoInvalido() {
        String hash = PasswordUtil.hash("Secreto2026!");
        assertTrue(PasswordUtil.matches("Secreto2026!", hash));
        assertFalse(PasswordUtil.matches("OtraClave", hash));
        assertFalse(PasswordUtil.matches(null, hash));
        assertFalse(PasswordUtil.matches("Secreto2026!", "sin-separador"));
        assertFalse(PasswordUtil.matches("Secreto2026!", "%%%:%%%"));
    }
}
