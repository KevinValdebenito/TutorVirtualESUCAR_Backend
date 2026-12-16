# Tutor Virtual ESUCAR — Backend (Microservicios Spring Boot)

Backend REST desarrollado en **Java 17 + Spring Boot 4.2.0 + Spring Data JPA + H2 Database (persistente en archivo)** para la aplicación móvil **Tutor Virtual ESUCAR** (Asignatura **DSY1105 — Desarrollo de Aplicaciones Móviles**, Duoc UC).

## Arquitectura de Microservicios

| Microservicio | Puerto | Base de datos H2 | Consola H2 (solo `localhost`) | Responsabilidad |
| :--- | :---: | :--- | :--- | :--- |
| `usuarios-service` | `8081` | `jdbc:h2:file:./data/usuariosdb` | `http://localhost:8081/h2-console` | Autenticación, registro, recuperación de contraseña, 4 roles institucionales y CRUD de usuarios/perfiles. |
| `academico-service` | `8082` | `jdbc:h2:file:./data/academicodb` | `http://localhost:8082/h2-console` | CRUD completo de Hitos (Calendario ESUCAR 2026), Avances de tesis y Preguntas Frecuentes (FAQs). |

> **Nota para emulador Android:** desde Android Studio Emulator, `localhost` del PC se accede mediante `http://10.0.2.2:8081/` y `http://10.0.2.2:8082/`.  
> **Seguridad en redes compartidas:** la consola H2 está restringida únicamente a `localhost` (`web-allow-others=false`), CORS solo habilita orígenes locales (`localhost`, `127.0.0.1`, `10.0.2.2`) y las contraseñas se almacenan encriptadas con **SHA-256 + salt aleatorio**.

---

## Cuentas de Prueba (Datos Ficticios ESUCAR)

| Rol | Nombre | Correo | Contraseña | RUT |
| :--- | :--- | :--- | :--- | :--- |
| `ESTUDIANTE` | Sargento 2° Rodrigo Morales | `rodrigo.morales@esucar.cl` | `Esucar2026!` | `18.345.678-9` |
| `PROFESOR_GUIA` | Prof. Nelson Melo | `nelson.melo@esucar.cl` | `Guia2026!` | `12.456.789-0` |
| `COORDINADOR` | Suboficial Mayor Claudia Fuentes | `claudia.fuentes@esucar.cl` | `Coord2026!` | `14.222.333-4` |
| `ADMINISTRADOR` | Administrador TI ESUCAR | `admin@esucar.cl` | `Admin2026!` | `11.111.111-1` |

---

## Endpoints Expuestos

### 1. `usuarios-service` (`http://localhost:8081`)
- `GET /api/health` — Estado del microservicio
- `GET /api/roles` — Catálogo de los 4 roles y sus permisos
- `POST /api/auth/login` — Inicio de sesión
- `POST /api/auth/register` — Registro de nuevo usuario
- `POST /api/auth/recover` — Solicitud de código de recuperación (valida correo + RUT)
- `POST /api/auth/reset-password` — Restablecimiento de contraseña con código
- `GET /api/usuarios` — Listar usuarios (filtro opcional `?rol=ESTUDIANTE`)
- `GET /api/usuarios/{id}` — Obtener usuario por ID
- `POST /api/usuarios` — Crear usuario (Admin)
- `PUT /api/usuarios/{id}` — Actualizar perfil o usuario
- `DELETE /api/usuarios/{id}` — Eliminar usuario

### 2. `academico-service` (`http://localhost:8082`)
- `GET /api/health` — Estado del microservicio
- `GET /api/hitos` (opcional `?estado=EN_DESARROLLO`) / `GET /api/hitos/{id}` / `POST /api/hitos` / `PUT /api/hitos/{id}` / `DELETE /api/hitos/{id}`
- `GET /api/avances` (opcional `?hitoId=1`) / `GET /api/avances/{id}` / `POST /api/avances` / `PUT /api/avances/{id}` / `DELETE /api/avances/{id}`
- `GET /api/faqs` (opcional `?categoria=&q=`) / `GET /api/faqs/categorias` / `GET /api/faqs/{id}` / `POST /api/faqs` / `PUT /api/faqs/{id}` / `DELETE /api/faqs/{id}`

---

## Ejemplos de Solicitudes y Respuestas (JSON para Postman / Retrofit)

### Inicio de sesión — `POST http://localhost:8081/api/auth/login`
**Request:**
```json
{
  "email": "rodrigo.morales@esucar.cl",
  "password": "Esucar2026!"
}
```
**Response (`200 OK`):**
```json
{
  "mensaje": "Sesión iniciada correctamente como Estudiante",
  "usuario": {
    "id": 1,
    "nombre": "Sargento 2° Rodrigo Morales",
    "rut": "18.345.678-9",
    "grado": "Sargento 2°",
    "email": "rodrigo.morales@esucar.cl",
    "rol": "ESTUDIANTE",
    "rolNombreVisible": "Estudiante",
    "asignatura": "Trabajo de Título II",
    "temaTesis": "Optimización del patrullaje preventivo mediante análisis georreferenciado",
    "profesorGuia": "Prof. Nelson Melo",
    "direccion": "Av. Rodrigo de Araya 2601, Macul",
    "activo": true,
    "permisos": ["VER_GUIA", "VER_FAQS", "VER_HITOS", "REGISTRAR_AVANCES", "EDITAR_PERFIL"]
  },
  "permisos": ["VER_GUIA", "VER_FAQS", "VER_HITOS", "REGISTRAR_AVANCES", "EDITAR_PERFIL"]
}
```

### Recuperar contraseña — `POST http://localhost:8081/api/auth/recover`
**Request:**
```json
{
  "email": "rodrigo.morales@esucar.cl",
  "rut": "18.345.678-9"
}
```
**Response (`200 OK`):**
```json
{
  "mensaje": "Código de verificación generado correctamente. Úsalo para restablecer tu contraseña.",
  "email": "rodrigo.morales@esucar.cl",
  "codigoTemporal": "482910"
}
```

### Actualizar hito — `PUT http://localhost:8082/api/hitos/1`
**Request:**
```json
{
  "titulo": "Hito 1: Planteamiento del Problema (Estado de Avance 1)",
  "descripcion": "Definir el problema de investigación en seguridad pública y objetivos.",
  "fechaLimite": "24/04/2026",
  "estado": "APROBADO",
  "porcentajeAvance": 100,
  "comentariosDocente": "Objetivos correctamente alineados a la matriz de consistencia."
}
```
**Response (`200 OK`):**
```json
{
  "id": 1,
  "titulo": "Hito 1: Planteamiento del Problema (Estado de Avance 1)",
  "descripcion": "Definir el problema de investigación en seguridad pública y objetivos.",
  "formatoRequerido": "Documento Word / PDF bajo norma institucional ESUCAR y APA 7",
  "fechaLimite": "24/04/2026",
  "estado": "APROBADO",
  "porcentajeAvance": 100,
  "ponderacion": "20%",
  "asignatura": "Trabajo de Título II",
  "comentariosDocente": "Objetivos correctamente alineados a la matriz de consistencia.",
  "criteriosEvaluacion": "Problema claramente delimitado\nPregunta de investigación coherente\nObjetivos general y específicos alineados con matriz de consistencia"
}
```

### Registrar avance — `POST http://localhost:8082/api/avances`
> La app móvil debe enviar el correo real del usuario autenticado en `autorEmail`.

**Request:**
```json
{
  "hitoId": 1,
  "titulo": "Matriz de consistencia revisada",
  "descripcion": "Se ajustaron los verbos de los 3 objetivos específicos según pauta ESUCAR.",
  "horasDedicadas": 3,
  "autorEmail": "rodrigo.morales@esucar.cl"
}
```
**Response (`201 Created`):**
```json
{
  "id": 3,
  "hitoId": 1,
  "titulo": "Matriz de consistencia revisada",
  "descripcion": "Se ajustaron los verbos de los 3 objetivos específicos según pauta ESUCAR.",
  "fecha": "15/12/2026",
  "horasDedicadas": 3,
  "rutaAdjunto": null,
  "autorEmail": "rodrigo.morales@esucar.cl"
}
```

### Respuesta estándar de error (`400 Bad Request` / `401` / `404`)
```json
{
  "timestamp": "2026-12-15T23:00:00Z",
  "status": 400,
  "error": "Datos de entrada inválidos",
  "mensaje": "Revise los campos marcados en la solicitud.",
  "detalles": {
    "autorEmail": "El correo del autor debe tener formato válido"
  }
}
```

---

## Cómo Ejecutar

### Opción rápida (Windows PowerShell)
```powershell
.\iniciar-backend.ps1
```

### Ejecución manual
```powershell
# Terminal 1
cd usuarios-service
.\mvnw.cmd spring-boot:run

# Terminal 2
cd academico-service
.\mvnw.cmd spring-boot:run
```

### Ejecutar pruebas y ver reporte de cobertura JaCoCo
```powershell
cd usuarios-service; .\mvnw.cmd test
cd ..\academico-service; .\mvnw.cmd test
```
Los reportes HTML de cobertura se generan automáticamente en:
- `usuarios-service/target/site/jacoco/index.html`
- `academico-service/target/site/jacoco/index.html`
