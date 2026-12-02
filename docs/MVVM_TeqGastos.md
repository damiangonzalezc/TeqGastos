# Arquitectura MVVM en TeqGastos — Guía para la interrogación

## 1. ¿Qué es MVVM? (respuesta corta)

**Model – View – ViewModel**: patrón que separa la app en tres responsabilidades.

| Capa | Qué hace | En TeqGastos |
|---|---|---|
| **Model** | Datos y reglas de negocio | `domain/` + `data/` (Room, repositorio, validadores) |
| **View** | Dibuja la pantalla y avisa lo que hace el usuario | `ui/screens/*/…Screen.kt` (Jetpack Compose) |
| **ViewModel** | Guarda el estado de la pantalla y decide qué hacer con cada acción | `ui/screens/*/…ViewModel.kt` |

**Regla de oro:** la View **no decide nada**. Solo muestra el estado que le da el ViewModel y le envía eventos ("el usuario escribió", "tocó guardar").

---

## 2. Estructura de carpetas

```
cl/duoc/teqgastos/
├── domain/                 ← MODEL: reglas puras (sin Android)
│   ├── Modelos.kt              Gasto, Categoria, EstadoGasto, Rol, MedioPago…
│   ├── GastoValidator.kt       Validaciones del formulario de gasto
│   ├── LoginValidator.kt       Validaciones del login
│   ├── FlujoAprobacion.kt      Máquina de estados (quién puede hacer qué)
│   └── ErpExporter.kt          Genera el CSV para el ERP
├── data/                   ← MODEL: de dónde salen los datos
│   ├── local/                  Room: GastoEntity, HistorialEntity, GastoDao, AppDatabase
│   ├── repository/             GastoRepository (única puerta a los datos)
│   ├── session/                SessionManager (usuario logueado)
│   └── settings/               SettingsRepository (tema claro/oscuro)
├── ui/
│   ├── screens/            ← VIEW + VIEWMODEL, una carpeta por pantalla
│   │   ├── login/   home/   form/   detail/   settings/
│   ├── components/             Piezas reutilizables (ValidatedTextField, EstadoChip…)
│   ├── navigation/             AppNavigation (rutas y transiciones)
│   ├── theme/                  Colores claro/oscuro y paleta de estados
│   └── AppViewModelProvider.kt Fábrica que crea los ViewModels
├── util/                   Cámara, GPS, compartir archivo
├── TeqGastosApp.kt         AppContainer (dependencias)
└── MainActivity.kt         Punto de entrada
```

Cada pantalla tiene **dos archivos**: `XScreen.kt` (View) y `XViewModel.kt` (ViewModel).

---

## 3. Cómo fluyen los datos

```
   ┌────────────────────┐   evento (onMonto, guardar)    ┌──────────────────────┐
   │  VIEW (Compose)    │ ─────────────────────────────▶ │  VIEWMODEL           │
   │  GastoFormScreen   │                                │  GastoFormViewModel  │
   │                    │ ◀───────────────────────────── │  _ui: MutableStateFlow│
   └────────────────────┘   estado (StateFlow<UiState>)  └──────────┬───────────┘
                                                                     │ usa
                                     ┌───────────────────────────────┼────────────────┐
                                     ▼                               ▼                ▼
                             GastoValidator                  GastoRepository    SessionManager
                             (reglas puras)                         │
                                                                    ▼
                                                        Room (GastoDao → SQLite)
```

- **Hacia arriba van eventos** (funciones del ViewModel).
- **Hacia abajo va estado** (un `StateFlow` que la pantalla observa).
- A esto se le llama **flujo unidireccional de datos**.

---

## 4. Ejemplo completo: registrar un gasto

1. El técnico escribe el monto. `GastoFormScreen` llama a `vm.onMonto("25000")`.
2. El ViewModel actualiza su estado:
   ```kotlin
   fun onMonto(v: String) = actualizar { it.copy(monto = v.filter(Char::isDigit).take(9)) }
   ```
3. Toca **Guardar**. Se llama a `vm.guardar()`, que:
   - Valida con `GastoValidator.validar(...)`, una función pura que devuelve un `GastoErrores` con un mensaje por campo.
   - Si hay errores, actualiza `errores` e `intentosFallidos`. La pantalla muestra los mensajes en rojo, el botón se sacude y el teléfono vibra.
   - Si está todo bien, consulta `repo.comprobanteYaRendido(...)` para evitar la boleta duplicada.
   - Luego llama a `repo.registrar(gasto, autor)`, que guarda el gasto y el historial en una transacción de Room.
   - Por último marca `guardado = true`, y la pantalla muestra un Toast y vuelve atrás.
4. La lista de Home se actualiza **sola**: el DAO devuelve un `Flow`, Room emite la lista nueva y `HomeViewModel` la transforma en el estado de la pantalla.

**Puntos clave para decir:**
- La pantalla nunca llama a Room ni al validador.
- El ViewModel no conoce botones ni colores; solo maneja datos.

---

## 5. Gestión de estado

**UiState:** cada pantalla tiene una `data class` con **todo** lo que muestra. Ejemplos: `GastoFormUiState`, `HomeUiState`, `DetalleUiState`.

```kotlin
private val _ui = MutableStateFlow(GastoFormUiState())   // privado: solo el VM lo modifica
val ui: StateFlow<GastoFormUiState> = _ui.asStateFlow()  // público: solo lectura
```

La pantalla lo observa así:

```kotlin
val ui by vm.ui.collectAsStateWithLifecycle()
```

Cuando cambia el estado, Compose **recompone** (redibuja) solo lo necesario.

| Herramienta | Para qué la usamos |
|---|---|
| `MutableStateFlow` / `StateFlow` | Estado observable del ViewModel |
| `.update { it.copy(...) }` | Cambiar el estado de forma inmutable y segura |
| `combine(...)` | Unir varias fuentes. Ej.: en Home, usuario + gastos + filtro |
| `flatMapLatest` | Cambiar la consulta según el rol (técnico, jefatura o finanzas) |
| `stateIn(viewModelScope, WhileSubscribed(5000))` | Convertir un `Flow` de Room en `StateFlow`; se detiene 5 s después de salir de la pantalla |
| `viewModelScope.launch` | Ejecutar tareas de base de datos sin bloquear la UI; se cancelan si el ViewModel muere |
| `SavedStateHandle` | Recibir el `id` del gasto desde la navegación (detalle y corrección) |

**¿Por qué los datos no se pierden al girar el teléfono?** Porque el estado vive en el ViewModel, que sobrevive a los cambios de configuración. La pantalla se destruye y se vuelve a crear, pero el ViewModel sigue igual.

---

## 6. Validaciones desacopladas (criterio IE 2.2.1)

Toda la lógica de validación está en `domain/`, que **no importa nada de Android**:

- **`GastoValidator`:** campos obligatorios, monto mayor a 0 y bajo el tope de la categoría, fecha válida, no futura y dentro de 30 días, proveedor de al menos 3 caracteres, N° de comprobante numérico y foto obligatoria.
- **`LoginValidator`:** correo con formato válido y terminado en `@teqmed.cl`; contraseña de al menos 6 caracteres con un número.
- **`FlujoAprobacion`:** qué acciones puede hacer cada rol en cada estado.

**Cómo se ve en la UI:** `ValidatedTextField` recibe `error: String?`.
- Si es `null`, el campo es válido y muestra un check verde.
- Si trae texto, muestra borde e ícono rojos y un mensaje animado.

El componente **no sabe por qué** hay error; solo lo muestra.

**Revalidación en vivo:** después del primer intento de guardar, cada cambio en un campo vuelve a validar el formulario. Así el error desaparece apenas el usuario lo corrige.

**Prueba de que está desacoplado:** las reglas tienen **tests unitarios** (`GastoValidatorTest`, `FlujoAprobacionTest`) que corren sin emulador.

---

## 7. Persistencia local (criterio IE 2.3.1)

| Pieza | Rol |
|---|---|
| `GastoEntity` | Tabla `gastos`. Tiene un **índice único** (proveedor + N° comprobante): la base de datos no permite boletas duplicadas |
| `HistorialEntity` | Tabla `historial` (auditoría), con clave foránea al gasto |
| `GastoDao` | Consultas SQL. Las de lectura devuelven `Flow`, así que la UI se actualiza sola |
| `AppDatabase` | Configura Room. Usa un *singleton*: una sola instancia en toda la app |
| `GastoRepository` | Traduce entre entidades (BD) y modelos (dominio). Usa `withTransaction` para guardar el gasto y su historial juntos |
| `SessionManager` / `SettingsRepository` | `SharedPreferences` para la sesión y el tema |

**¿Por qué un Repository?** Los ViewModels no saben si los datos vienen de Room, de una API o de un archivo. En la EFT se puede agregar sincronización con un servidor **sin tocar los ViewModels**.

---

## 8. Inyección de dependencias (manual)

1. **`AppContainer`**, en `TeqGastosApp.kt`, crea **una sola vez** el repositorio, la sesión y los ajustes.
2. **`AppViewModelProvider.Factory`** crea cada ViewModel pasándole lo que necesita:
   ```kotlin
   initializer { GastoFormViewModel(createSavedStateHandle(), deps().gastoRepository, deps().sessionManager) }
   ```
3. En la pantalla se pide el ViewModel así:
   ```kotlin
   vm: GastoFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
   ```

Si preguntan por Hilt: es la versión automática de esto mismo. Elegimos hacerlo a mano para que se vea claramente de dónde viene cada dependencia.

---

## 9. Recursos nativos dentro de MVVM

| Recurso | Dónde se pide | Qué recibe el ViewModel |
|---|---|---|
| **Cámara** | `GastoFormScreen`, con `rememberLauncherForActivityResult(TakePicture)` y el permiso `CAMERA` | Solo la URI de la foto: `vm.onFotoTomada(uri)` |
| **GPS** | `GastoFormScreen`, con el permiso de ubicación y `LocationHelper` (`LocationManager`) | Solo latitud y longitud: `vm.onUbicacion(lat, lon)` |
| Mapas / compartir | Intents lanzados desde la pantalla (`geo:` y `ACTION_SEND`) | El ViewModel genera el CSV (`generarExportacion()`) |

**¿Por qué los permisos están en la pantalla y no en el ViewModel?** Porque pedir permisos y abrir la cámara necesita una Activity. El ViewModel **no debe guardar referencias a Activity ni a Context**, porque eso provoca fugas de memoria. La pantalla hace la parte de Android y le pasa al ViewModel solo el resultado.

**Seguridad:**
- Las fotos se guardan en el almacenamiento **privado** de la app y se comparten mediante `FileProvider`.
- Los permisos se piden **en el momento de uso**, no al abrir la app.
- Si el usuario niega el permiso de ubicación, el gasto se puede guardar igual, porque la ubicación es opcional.

---

## 10. Navegación

`AppNavigation.kt` define las rutas: `login`, `home`, `gasto?id={id}`, `detalle/{id}` y `ajustes`.
- La misma pantalla de formulario sirve para **crear** (sin id) y **corregir** (con id).
- Las transiciones son deslizantes con desvanecido.
- Al cerrar sesión se limpia la pila con `popUpTo(0)`, así el botón atrás no vuelve a la app.

---

## 11. Preguntas probables y respuestas

**1. ¿Por qué usaron MVVM?**
Para separar responsabilidades: la UI solo dibuja, el ViewModel maneja el estado y el Model tiene datos y reglas. Así el código es más fácil de mantener y probar, y se puede cambiar la UI sin tocar la lógica.

**2. ¿Dónde están las validaciones?**
En `domain/GastoValidator.kt` y `LoginValidator.kt`. Son funciones puras: reciben los datos y devuelven los errores. El ViewModel las llama y la pantalla solo muestra el resultado.

**3. ¿Qué pasa si el usuario gira el teléfono a mitad del formulario?**
No pierde nada, porque el estado está en el ViewModel y este sobrevive al cambio de configuración.

**4. ¿Qué diferencia hay entre `_ui` y `ui`?**
`_ui` es `MutableStateFlow`, privado, y solo el ViewModel lo cambia. `ui` es `StateFlow` público de solo lectura. Así la View no puede modificar el estado directamente.

**5. ¿Cómo se actualiza la lista después de guardar un gasto?**
El DAO devuelve `Flow<List<GastoEntity>>`. Cuando Room inserta, emite la lista nueva automáticamente; `HomeViewModel` la combina con el usuario y el filtro, y la pantalla se recompone.

**6. ¿Cómo evitan que una boleta se rinda dos veces?**
Con dos barreras:
- El ViewModel consulta `comprobanteYaRendido()` antes de guardar y muestra el error en el campo.
- La tabla tiene un índice único en proveedor + N° de comprobante, así que la base de datos lo rechaza aunque se salte la primera validación.

**7. ¿Cómo sabe la app qué botones mostrar a cada rol?**
`FlujoAprobacion.accionesPermitidas(rol, estado)` devuelve la lista. La pantalla dibuja un botón por cada acción. Además, el ViewModel vuelve a verificar la acción antes de aplicarla.

**8. ¿Qué es `viewModelScope`?**
Un ámbito de corrutinas atado al ViewModel. Lo usamos para operaciones de base de datos en segundo plano; si el ViewModel se destruye, las tareas se cancelan solas.

**9. ¿Por qué un Repository y no llamar directo al DAO?**
Porque centraliza el acceso a datos y convierte entidades en modelos de dominio. Si mañana se agrega una API, solo cambia el repositorio.

**10. ¿Para qué sirve `SavedStateHandle`?**
Para recibir argumentos de navegación en el ViewModel; por ejemplo, el `id` del gasto en Detalle y en Corregir.

**11. ¿Dónde se guarda la sesión?**
En `SharedPreferences`, a través de `SessionManager`. Expone un `StateFlow<Usuario?>` que observan los ViewModels.

**12. ¿Qué animaciones hay y qué aportan?**
- Transiciones entre pantallas, que dan fluidez.
- Mensajes de error que aparecen y desaparecen, y el botón que se sacude ante errores: retroalimentación.
- Montos que cuentan hasta su valor y colores de estado que cambian con transición: muestran que algo cambió.
- Barra de avance del formulario: muestra cuánto falta.
- Logo con rebote en el login.

**13. ¿Cómo manejan el modo oscuro?**
`TeqGastosTheme` elige el esquema de colores claro u oscuro de Material 3 y una paleta de estados propia, entregada con `CompositionLocal`. La preferencia (Sistema, Claro u Oscuro) se guarda en `SettingsRepository` y `MainActivity` la observa.

**14. ¿Cómo se prueba la lógica?**
Con los tests JUnit de `app/src/test` (`./gradlew test`). Corren sin emulador porque `domain/` no depende de Android.

**15. ¿Qué mejorarían para la EFT?**
- Sincronización con un servidor (el caso pide trabajar sin conexión y sincronizar).
- Conversión UF y moneda extranjera con una API de indicadores.
- Importar traslados desde TeqRuta.
- Autenticación real.
- Migraciones de Room en lugar de recrear la base.
- Inyección de dependencias con Hilt.

---

## 12. Resumen en 30 segundos

> "TeqGastos usa MVVM. Cada pantalla de Compose observa un `StateFlow` de su ViewModel y le envía eventos. El ViewModel valida con reglas que viven en `domain/`, sin depender de Android, y guarda o lee a través de `GastoRepository`, que usa Room. Como Room devuelve `Flow`, la UI se actualiza sola cuando cambian los datos. Las dependencias se crean una vez en `AppContainer` y se entregan con una Factory. Cámara y GPS se piden en la pantalla, porque necesitan la Activity, y el ViewModel solo recibe el resultado."
