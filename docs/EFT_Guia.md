# TeqGastos · Guía para la EFT (DSY1105)

Cómo levantar todo, probarlo y qué entregar para cada criterio de la pauta.

---

## 0. Qué hay en el proyecto

```
TeqGastos/
├── app/                      App Android (Kotlin + Compose)
├── backend/
│   ├── ms-usuarios/          Microservicio de usuarios y login   → puerto 8081 · BD teqgastos_usuarios
│   └── ms-gastos/            Microservicio de gastos y flujo     → puerto 8082 · BD teqgastos_gastos
├── keystore/teqgastos.jks    Llave de firma del APK
├── keystore.properties       Datos de la firma (no se sube a GitHub)
└── docs/                     Guías (esta, MVVM, mapa del código)
```

| Pieza | Tecnología |
|---|---|
| App | Kotlin, Jetpack Compose, MVVM, Retrofit, Room (caché sin conexión) |
| Microservicios | Java 17, Spring Boot 3.4, Spring Data JPA, Bean Validation, Swagger |
| Base de datos | MySQL (XAMPP) — las bases y tablas se crean solas |
| API externa | mindicador.cl (UF y dólar del día) |

---

## 1. Levantar el backend (una vez por sesión)

1. **XAMPP:** abre el panel y presiona **Start** en **MySQL** (Apache no es necesario).
2. **ms-usuarios:** en IntelliJ IDEA, *File → Open* → carpeta `backend/ms-usuarios` → espera que Maven descargue las dependencias → ejecuta `MsUsuariosApplication`.
3. **ms-gastos:** igual, con `backend/ms-gastos` → ejecuta `MsGastosApplication`.
   - Inicia **primero ms-usuarios**: ms-gastos le consulta los usuarios y roles.
4. **Comprueba que funcionan** abriendo en el navegador:
   - http://localhost:8081/swagger-ui.html
   - http://localhost:8082/swagger-ui.html

Al primer arranque se crean estos usuarios (contraseña **clave123**):

| Correo | Rol |
|---|---|
| tecnico@teqmed.cl | TECNICO |
| ana@teqmed.cl | TECNICO |
| jefe@teqmed.cl | JEFATURA |
| finanzas@teqmed.cl | FINANZAS |

> Si tu MySQL de XAMPP tiene contraseña para `root`, escríbela en `spring.datasource.password` dentro de `src/main/resources/application.properties` de cada microservicio.

### Endpoints

**ms-usuarios (8081)**

| Método | Ruta | Uso |
|---|---|---|
| POST | /api/auth/login | Login con correo, contraseña y rol |
| GET | /api/usuarios | Listar usuarios |
| GET | /api/usuarios/{id} · /api/usuarios/email/{email} | Obtener usuario |
| POST | /api/usuarios | Crear usuario |
| PUT | /api/usuarios/{id} | Actualizar usuario |
| DELETE | /api/usuarios/{id} | Eliminar usuario |

**ms-gastos (8082)**

| Método | Ruta | Uso |
|---|---|---|
| GET | /api/gastos?tecnico=&estado= | Listar (filtros opcionales) |
| GET | /api/gastos/{id} | Obtener gasto |
| GET | /api/gastos/{id}/historial | Historial de auditoría |
| POST | /api/gastos | Crear (valida tope, plazo y duplicado → 409) |
| PUT | /api/gastos/{id}?autor= | Corregir gasto observado |
| PATCH | /api/gastos/{id}/estado | Aprobar / observar / rechazar / pagar |
| DELETE | /api/gastos/{id}?autor= | Eliminar gasto pendiente u observado |
| GET | /api/gastos/exportar | CSV para el ERP |

**Comunicación entre microservicios:** antes de crear un gasto o cambiar su estado, ms-gastos consulta a ms-usuarios si el usuario existe y qué rol tiene.

---

## 2. Conectar la app

1. Abre `TeqGastos/` en **Android Studio** y espera la sincronización de Gradle.
2. Elige dónde correrla:
   - **Emulador:** la IP por defecto **10.0.2.2** ya apunta a tu computador. No cambies nada.
   - **Teléfono físico:** el teléfono y el PC deben estar en la **misma red Wi-Fi**.
     1. En el PC, abre `cmd` y escribe `ipconfig`. Copia la **Dirección IPv4** (ej. `192.168.1.20`).
     2. En la app, en el login, toca **Servidor** y escribe esa IP (también se puede cambiar en Ajustes).
     3. Si no conecta, permite Java en el **Firewall de Windows** (redes privadas) o desactívalo mientras pruebas.
3. Ingresa con un usuario de la tabla y el rol correcto.

---

## 3. Demostración sugerida (cubre la pauta)

1. **Login con errores** (vacío) → login con rol incorrecto (lo rechaza el servidor) → login correcto como técnico.
2. **Bandeja:** tarjeta con **UF y dólar del día** (API externa). Desliza hacia abajo para sincronizar.
3. **Nuevo gasto:** validaciones, cámara y GPS → **Guardar** (POST). Muéstralo en Swagger o en phpMyAdmin.
4. **Duplicado:** registra la misma boleta → el servidor responde **409** y la app lo muestra en el campo.
5. **Detalle:** equivalencia en **UF y US$**. Toca el basurero para **eliminar** (DELETE) un gasto pendiente.
6. **Jefatura:** observar con motivo (PATCH) → el técnico **corrige** (PUT) → jefatura aprueba.
7. **Finanzas:** registra el pago y **exporta** el CSV desde el servidor.
8. **Sin servidor:** apaga ms-gastos → la app sigue mostrando los datos guardados y avisa que no hay conexión.

---

## 4. Pruebas unitarias y cobertura (IE 3.2.1)

**App (≥ 80 % del código lógico):**
```
gradlew jacocoLogicaReport
```
- Reporte: `app/build/reports/jacoco/jacocoLogicaReport/html/index.html`
- Cubre el dominio (validaciones, flujo, conversión), los ViewModels, los mapeos de la API y el manejo de errores de red.
- Las pantallas (Compose) y el acceso a Room/Android no son "código lógico" y quedan fuera del cálculo.
- Saca una **captura del reporte** con el porcentaje para la entrega.

**Microservicios:** en IntelliJ, clic derecho en `src/test/java` → **Run 'All Tests' with Coverage**. También puedes usar `mvn test`.
- `ReglasGastoTest`, `GastoServiceTest`, `GastoControllerTest`
- `UsuarioServiceTest`, `UsuarioControllerTest`

---

## 5. APK firmado (IE 3.3.1)

La firma ya está configurada:
- **Llave:** `keystore/teqgastos.jks`, alias `teqgastos`.
- **Datos:** `keystore.properties`, con la contraseña **TeqGastos2026** para el almacén y la llave.
- **Configuración:** `app/build.gradle.kts`, en `signingConfigs.release`, lee `keystore.properties`.

**Generar el APK:**
- Opción A: en Android Studio, menú **Build → Generate Signed App Bundle / APK → APK**. Elige `keystore/teqgastos.jks`, ingresa los datos de arriba y selecciona **release**.
- Opción B: en la terminal, `gradlew assembleRelease`.

El APK queda en `app/build/outputs/apk/release/app-release.apk`.

**Verificar la firma** (opcional, en la carpeta del SDK `build-tools/<versión>`):
```
apksigner verify --print-certs app-release.apk
```

**Qué entregar:** `app-release.apk`, `app/build.gradle.kts`, `teqgastos.jks` y `keystore.properties`. El `.jks` y el `.properties` están en `.gitignore` para no publicar claves en GitHub. Si el docente los pide en el repositorio, quita esas líneas del `.gitignore` o entrégalos en la plataforma del ramo.

> Si prefieres tu propia llave, crea otra desde el mismo asistente de Android Studio (*Create new…*) y actualiza `keystore.properties`.

---

## 6. GitHub y Trello (IE 3.3.2)

La pauta exige **colaboración real y repartida**: commits técnicos de **ambos integrantes** y tareas asignadas.

**Tablero Trello sugerido**
- **Columnas:** Backlog · En progreso · En revisión · Hecho.
- **Tarjetas:**
  - ms-usuarios: login y CRUD
  - ms-gastos: CRUD y reglas
  - Comunicación ms-gastos → ms-usuarios
  - Integración Retrofit en la app
  - Caché Room sin conexión
  - API mindicador (UF y dólar)
  - Eliminar gasto desde la app
  - Tests de ViewModels + JaCoCo
  - Tests de microservicios
  - Firma y APK release
  - Video y documentación
- Asigna cada tarjeta a un integrante, con fecha, y enlaza el commit o PR correspondiente.

**Commits** (en español, uno por cambio lógico, repartidos entre los dos):
```
feat(ms-usuarios): login por rol con BCrypt y CRUD de usuarios
feat(ms-gastos): CRUD de gastos con reglas de tope, plazo y duplicado
feat(ms-gastos): flujo de estados e historial de auditoría
feat(ms-gastos): validar técnico y rol consultando ms-usuarios
feat(app): cliente Retrofit y repositorio remoto con caché Room
feat(app): indicadores UF y dólar desde mindicador.cl
feat(app): eliminar gasto y configurar IP del servidor
test(app): pruebas de ViewModels y reporte JaCoCo
test(backend): pruebas de servicios y controladores
build(app): firma release con keystore.properties
docs: guía de ejecución y entrega EFT
```
Trabajen en ramas (`feature/...`) y unan con **Pull Requests** revisados por el otro integrante: eso evidencia la colaboración.

---

## 7. Problemas comunes

| Síntoma | Solución |
|---|---|
| "No se pudo conectar con el servidor" | Revisa que los dos microservicios estén corriendo, que la IP sea la correcta y el firewall |
| ms-gastos responde 503 | ms-usuarios está apagado |
| `Communications link failure` al iniciar | MySQL de XAMPP no está encendido |
| `Access denied for user 'root'` | Pon la contraseña de MySQL en `application.properties` |
| UF/dólar "no disponibles" | El teléfono no tiene internet (mindicador.cl es externo) |
| Gradle: "keystore not found" en release | Revisa que `keystore.properties` y `keystore/teqgastos.jks` existan |
