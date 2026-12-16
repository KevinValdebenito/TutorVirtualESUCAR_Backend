# Tutor Virtual ESUCAR — Backend (Microservicios Spring Boot)

Backend REST desarrollado en **Java 17 + Spring Boot 4.2.0 + Spring Data JPA + H2 Database (persistente en archivo)** para la aplicación móvil **Tutor Virtual ESUCAR** (Asignatura **DSY1105 — Desarrollo de Aplicaciones Móviles**, Duoc UC).

## Arquitectura de Microservicios

| Microservicio | Puerto | Base de datos H2 | Consola H2 (solo `localhost`) | Responsabilidad |
| :--- | :---: | :--- | :--- | :--- |
| `usuarios-service` | `8081` | `jdbc:h2:file:./data/usuariosdb` | `http://localhost:8081/h2-console` | Autenticación JWT (HS256), registro público (`ESTUDIANTE`), recuperación con expiración (15 min), 4 roles y CRUD de usuarios. |
| `academico-service` | `8082` | `jdbc:h2:file:./data/academicodb` | `http://localhost:8082/h2-console` | CRUD protegido por JWT/RBAC de Hitos (Calendario ESUCAR 2026 con fecha estricta `dd/MM/yyyy`), Avances y FAQs. |

## Controles de Seguridad Implementados
- **Secreto JWT externo obligatorio (cero claves en el repositorio):** ambos microservicios exigen la variable de entorno `JWT_SECRET` (mínimo 32 bytes) para arrancar; el servicio falla al iniciar si falta o es corta. El script `iniciar-backend.ps1` genera automáticamente un `JWT_SECRET` aleatorio efímero de 48 bytes en memoria compartido por ambos servicios.
- **Hash lento de contraseñas y códigos:** `PBKDF2WithHmacSHA256` (120.000 iteraciones + salt aleatorio de 16 bytes) tanto para contraseñas como para códigos de recuperación almacenados en BD.
- **Autenticación y autorización JWT (Nimbus JOSE+JWT HS256):** `POST /api/auth/login` emite un `Bearer token` firmado y verificado con **Nimbus JOSE+JWT** en ambos microservicios, validando firma HS256, expiración (`exp`), emisor (`iss = tutorvirtual-esucar-usuarios`) y audiencia (`aud = tutorvirtual-esucar-api`).
- **Control de acceso por rol (RBAC) y propiedad de datos:**
  - `POST /api/auth/register` (público) siempre asigna el rol `ESTUDIANTE` (evita escalamiento de privilegios).
  - `POST /api/usuarios` y `DELETE /api/usuarios/{id}`: solo `ADMINISTRADOR`.
  - `PUT /api/usuarios/{id}`: el propio usuario (sin poder cambiar su rol/estado) o `ADMINISTRADOR`.
  - `POST /api/hitos` y `DELETE /api/hitos/{id}`: `COORDINADOR` y `ADMINISTRADOR`.
  - `PUT /api/hitos/{id}`: `PROFESOR_GUIA`, `COORDINADOR` y `ADMINISTRADOR`.
  - `GET /api/avances` y `GET /api/avances/{id}`: `ESTUDIANTE` solo puede leer **sus propios avances** (`403` sobre avances ajenos); `PROFESOR_GUIA`, `COORDINADOR` y `ADMINISTRADOR` tienen acceso de supervisión.
  - `POST/PUT/DELETE /api/avances`: `ESTUDIANTE` (solo sobre sus propios avances; el cliente no envía `autorEmail`, el servidor lo toma exclusivamente del token JWT verificado) y `ADMINISTRADOR`.
  - `POST/PUT/DELETE /api/faqs`: `PROFESOR_GUIA`, `COORDINADOR` y `ADMINISTRADOR`.
- **Recuperación segura de contraseña:**
  - Código de 6 dígitos almacenado únicamente como **hash PBKDF2**, con expiración de **15 minutos** y límite de **5 intentos fallidos** (invalida el código al superarlo).
  - Enfriamiento de **60 segundos** por **(IP cliente + correo normalizado)** independiente de si la cuenta existe (`429 Too Many Requests` consistente: evita enumeración y evita que una IP externa bloquee al titular real).
  - **Pendiente para producción (SMTP):** el envío real del código por correo electrónico (SMTP / proveedor transaccional) queda pendiente fuera del alcance académico. Para poder demostrar y evaluar el flujo completo en laboratorio sin servidor SMTP, `app.recovery.demo-mode=true` incluye `codigoTemporal` junto a `avisoModoEvaluacion` (con `demo-mode=false`, el código no se expone hasta integrar un servicio SMTP).
- **Red y consola local:** H2 console limitada a `localhost` (`web-allow-others=false`) y CORS restringido a `localhost`, `127.0.0.1` y `10.0.2.2`.
- **Umbral obligatorio de cobertura:** `mvnw verify` ejecuta **JaCoCo** y exige un mínimo de **80%** de cobertura de líneas.

---

## Cuentas de Prueba (Datos Ficticios ESUCAR)

| Rol | Nombre | Correo | Contraseña | RUT |
| :--- | :--- | :--- | :--- | :--- |
| `ESTUDIANTE` | Sargento 2° Rodrigo Morales | `rodrigo.morales@esucar.cl` | `Esucar2026!` | `18.345.678-9` |
| `PROFESOR_GUIA` | Prof. Nelson Melo | `nelson.melo@esucar.cl` | `Guia2026!` | `12.456.789-0` |
| `COORDINADOR` | Suboficial Mayor Claudia Fuentes | `claudia.fuentes@esucar.cl` | `Coord2026!` | `14.222.333-4` |
| `ADMINISTRADOR` | Administrador TI ESUCAR | `admin@esucar.cl` | `Admin2026!` | `11.111.111-1` |

---

## Ejemplos de Solicitudes y Respuestas (JSON para Postman / Retrofit)

### 1. Inicio de sesión — `POST http://localhost:8081/api/auth/login` (Público)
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
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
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

### 2. Recuperar contraseña — `POST http://localhost:8081/api/auth/recover` (Público)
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
  "mensaje": "Código de verificación generado (válido por 15 minutos).",
  "email": "rodrigo.morales@esucar.cl",
  "codigoTemporal": "482910",
  "expiraEn": "2026-12-15T23:55:00"
}
```

### 3. Registrar avance — `POST http://localhost:8082/api/avances`
> Header obligatorio: `Authorization: Bearer <token>` (roles `ESTUDIANTE` o `ADMINISTRADOR`). El servidor asigna `autorEmail` directamente desde el token autenticado.

**Request:**
```json
{
  "hitoId": 1,
  "titulo": "Matriz de consistencia revisada",
  "descripcion": "Se ajustaron los verbos de los 3 objetivos específicos según pauta ESUCAR.",
  "horasDedicadas": 3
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

### 4. Actualizar hito — `PUT http://localhost:8082/api/hitos/1`
> Header obligatorio: `Authorization: Bearer <token>` (roles `PROFESOR_GUIA`, `COORDINADOR` o `ADMINISTRADOR`). La fecha límite se valida estrictamente como calendario real `dd/MM/yyyy`.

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

---

## Cómo Ejecutar

### Opción rápida (Windows PowerShell)
```powershell
.\iniciar-backend.ps1
```

### Verificar pruebas y umbral JaCoCo (≥ 80%)
```powershell
cd usuarios-service; .\mvnw.cmd verify
cd ..\academico-service; .\mvnw.cmd verify
```
Reportes HTML generados en:
- `usuarios-service/target/site/jacoco/index.html`
- `academico-service/target/site/jacoco/index.html`
