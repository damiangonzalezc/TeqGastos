# TeqGastos – Rendición de Gastos en Terreno

App Android y microservicios para **TEQMED SpA** (servicio técnico de equipamiento médico, Región del Biobío).
Los técnicos registran sus gastos de terreno en el momento, con foto del comprobante y ubicación;
la jefatura los aprueba, observa o rechaza, y Finanzas registra el pago y exporta al sistema contable.

**Asignatura:** DSY1105 – Desarrollo de Aplicaciones Móviles · Evaluación Final Transversal

**Integrantes:**
- _(Nombre integrante 1)_
- _(Nombre integrante 2)_

> Cómo levantar todo y qué entregar: **[docs/EFT_Guia.md](docs/EFT_Guia.md)**

## Arquitectura

```
 App Android (Kotlin + Compose, MVVM)
   │  Retrofit (JSON)                      Retrofit (HTTPS)
   ├──────────────► ms-usuarios :8081 ──►  MySQL teqgastos_usuarios
   │                     ▲
   │                     │ valida usuario y rol (RestClient)
   ├──────────────► ms-gastos   :8082 ──►  MySQL teqgastos_gastos
   │
   └──────────────► mindicador.cl (API externa: UF y dólar)

 Room en el teléfono = caché local: la app muestra los datos aunque no haya conexión.
```

## Funcionalidades

| Funcionalidad | Detalle |
|---|---|
| Login por rol | Validado por ms-usuarios (BCrypt). Técnico, Jefatura o Finanzas. IP del servidor configurable. |
| Bandeja por rol | Sincroniza con ms-gastos (deslizar para actualizar). Resumen, filtros por estado y valores de UF y dólar del día. |
| Registro de gasto | Categoría, medio de pago, monto, fecha, proveedor, N° boleta, **foto** (cámara) y **ubicación** (GPS). |
| Reglas de negocio | Tope por categoría, plazo de 30 días, fecha no futura y comprobante único; se validan en la app **y** en el servidor. |
| Flujo de aprobación | Pendiente → Aprobado / Observado / Rechazado → Pagado, con historial de auditoría. |
| CRUD completo | Crear, listar, corregir, cambiar estado y eliminar gastos desde la app. |
| API externa | mindicador.cl: UF y dólar del día y equivalencia de cada gasto en UF y US$. |
| Exportación ERP | CSV generado por ms-gastos (con respaldo local si no hay conexión). |
| Diseño | Modo claro y oscuro, paleta por estado con contraste AA y animaciones. |

## Tecnologías

**App:** Kotlin · Jetpack Compose (Material 3) · Navigation · ViewModel + StateFlow · Retrofit + Gson · Room · Coil · JUnit + coroutines-test · JaCoCo

**Backend:** Java 17 · Spring Boot 3.4 · Spring Data JPA · Bean Validation · springdoc (Swagger) · MySQL · JUnit 5 + Mockito

## Estructura de la app (MVVM)

```
app/src/main/java/cl/duoc/teqgastos/
├── domain/        Modelos, reglas y contratos (interfaces) — sin Android
├── data/
│   ├── remote/    Retrofit: APIs, DTOs, mapeos y traducción de errores
│   ├── local/     Room: caché de gastos e historial
│   ├── repository/Implementaciones: servidor como fuente de verdad + caché
│   ├── session/   Sesión del usuario
│   └── settings/  Tema e IP del servidor
├── ui/            Pantallas Compose + ViewModels, componentes, tema, navegación
└── util/          Cámara, GPS y compartir archivo
```

## Pruebas

- App: `gradlew jacocoLogicaReport` → reporte en `app/build/reports/jacoco/jacocoLogicaReport/html/index.html`
- Backend: `mvn test` en cada microservicio

## Recursos nativos

Cámara (foto del comprobante) y GPS (ubicación del gasto), ambos con permisos en tiempo de ejecución. Además: calendario, vibración, intent a mapas y compartir archivo.
