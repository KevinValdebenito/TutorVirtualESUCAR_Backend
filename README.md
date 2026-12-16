# Tutor Virtual ESUCAR — Backend (Microservicios Spring Boot)

Backend REST desarrollado en **Java 17 + Spring Boot 4.2.0 + Spring Data JPA + H2 Database (persistente en archivo)** para la aplicación móvil **Tutor Virtual ESUCAR** (Asignatura **DSY1105 — Desarrollo de Aplicaciones Móviles**, Duoc UC).

## Arquitectura de Microservicios

| Microservicio | Puerto | Base de datos H2 | Consola H2 | Responsabilidad |
| :--- | :---: | :--- | :--- | :--- |
| `usuarios-service` | `8081` | `jdbc:h2:file:./data/usuariosdb` | `http://localhost:8081/h2-console` | Autenticación, registro, recuperación de contraseña, 4 roles institucionales y CRUD de usuarios/perfiles. |
| `academico-service` | `8082` | `jdbc:h2:file:./data/academicodb` | `http://localhost:8082/h2-console` | CRUD completo de Hitos (Calendario ESUCAR 2026), Avances de tesis y Preguntas Frecuentes (FAQs). |

> **Nota para emulador Android:** desde Android Studio Emulator, `localhost` del PC se accede mediante `http://10.0.2.2:8081/` y `http://10.0.2.2:8082/`.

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
- `GET /api/hitos` / `GET /api/hitos/{id}` / `POST /api/hitos` / `PUT /api/hitos/{id}` / `DELETE /api/hitos/{id}`
- `GET /api/avances` (opcional `?hitoId=`) / `GET /api/avances/{id}` / `POST /api/avances` / `PUT /api/avances/{id}` / `DELETE /api/avances/{id}`
- `GET /api/faqs` (opcional `?categoria=&q=`) / `GET /api/faqs/categorias` / `GET /api/faqs/{id}` / `POST /api/faqs` / `PUT /api/faqs/{id}` / `DELETE /api/faqs/{id}`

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

### Ejecutar pruebas
```powershell
cd usuarios-service; .\mvnw.cmd test
cd ..\academico-service; .\mvnw.cmd test
```
