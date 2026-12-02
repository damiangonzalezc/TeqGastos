# TeqGastos — Cómo funciona la app y dónde está cada cosa

> Las rutas parten de `app/src/main/java/cl/duoc/teqgastos/`. El número después de `:` es la línea.
> En Android Studio, **Ctrl + Shift + N** busca el archivo y **Ctrl + G** salta a la línea.
> Si alguien edita un archivo, las líneas pueden moverse un poco: busca por el nombre de la función.

---

# PARTE 1 · Cómo funciona la app

## 1. Qué problema resuelve

TEQMED rendía los gastos de terreno con boletas en papel y una planilla a fin de mes. Eso causaba:
- boletas perdidas o ilegibles;
- comprobantes rendidos dos veces;
- gastos presentados fuera de plazo;
- aprobaciones que tardaban semanas.

**TeqGastos** permite que el técnico registre el gasto en el momento, con la foto de la boleta y la ubicación. El gasto pasa por un flujo de aprobación definido, todo desde el celular.

## 2. Los tres roles

| Rol | Qué ve | Qué puede hacer |
|---|---|---|
| **Técnico** | Solo sus gastos | Registrar gastos con foto y GPS; corregir los gastos observados |
| **Jefatura** | Todos los gastos del equipo | Aprobar, observar o rechazar los gastos pendientes |
| **Finanzas** | Solo los gastos aprobados y pagados | Registrar el pago y exportar a CSV para el ERP |

El rol se elige en el login. Es un prototipo sin servidor: sirve cualquier correo `@teqmed.cl` con una contraseña de al menos 6 caracteres que incluya un número.

## 3. Ciclo de vida de un gasto

```
                 Técnico registra
                        │
                        ▼
                 ┌─────────────┐
       ┌────────▶│  PENDIENTE  │ (azul)
       │         └──────┬──────┘
       │      Jefatura decide:
       │     ┌──────────┼──────────────┐
       │     ▼          ▼              ▼
       │ ┌─────────┐ ┌──────────┐ ┌───────────┐
       │ │OBSERVADO│ │ APROBADO │ │ RECHAZADO │ (rojo, final)
       │ │ (ámbar) │ │ (verde)  │ └───────────┘
       │ └────┬────┘ └────┬─────┘
       │      │           │ Finanzas registra el pago
       └──────┘           ▼
  Técnico corrige   ┌──────────┐
  y reenvía         │  PAGADO  │ (violeta, final)
                    └──────────┘
```

- **Observar** o **rechazar** exige escribir un motivo de al menos 10 caracteres.
- **Rechazar** y **registrar pago** piden confirmación, porque son decisiones definitivas.
- Cada cambio queda en el **historial**: quién lo hizo, cuándo y con qué comentario.

## 4. Pantallas

| Pantalla | Qué contiene |
|---|---|
| **Login** | Correo, contraseña con botón para mostrarla, selector de rol y aviso de prototipo. Si hay errores, el botón se sacude y el teléfono vibra. |
| **Inicio (bandeja)** | Tarjeta de resumen con montos según el rol, aviso de gastos observados (técnico), filtros por estado con contador y lista de gastos con barra de color por estado. Tiene botón **Nuevo gasto** (técnico) y **Exportar** (Finanzas). |
| **Nuevo / Corregir gasto** | Barra de avance, categoría, medio de pago, monto, fecha (con calendario), proveedor, N° de boleta, **foto** y **ubicación**. Al corregir, muestra arriba la observación de la jefatura. |
| **Detalle** | Foto, aviso del estado, datos, botón **Ver en mapa**, panel de decisión según el rol, botón **Corregir** (técnico, si está observado) e historial. |
| **Ajustes** | Perfil, tema **Sistema / Claro / Oscuro**, leyenda de colores de estado y cerrar sesión. |

## 5. Reglas de negocio

| Regla | Mensaje que ve el usuario |
|---|---|
| Tope por categoría (Peaje $15.000, Combustible $60.000…) | "Supera el tope de Peaje ($15.000)" |
| Máximo 30 días para rendir | "Fuera de plazo: máximo 30 días para rendir" |
| Fecha no futura y válida | "La fecha no puede ser futura" / "Formato válido: dd/mm/aaaa" |
| Foto obligatoria | "Toma una foto del comprobante" |
| Boleta no duplicada (proveedor + N°) | "Este comprobante ya fue rendido" |
| Correo corporativo | "Usa tu correo corporativo @teqmed.cl" |

## 6. Recorrido para la demo (unos 3 minutos)

1. **Login como Técnico** (`tecnico@teqmed.cl` / `clave123`). Primero toca *Ingresar* vacío para mostrar las validaciones.
2. **Nuevo gasto:**
   - toca *Guardar* sin datos para ver los errores y la sacudida;
   - elige *Peaje* y escribe 20000 para mostrar el error de tope;
   - corrige el monto, toma la foto, registra la ubicación y guarda.
3. **Ajustes:** cambia a modo oscuro para mostrar que los colores se adaptan. Luego cierra sesión.
4. **Login como Jefatura:** abre el gasto e intenta *Observar* sin motivo (error). Escribe el motivo y observa el gasto.
5. **Login como Técnico:** aparece el aviso ámbar. Toca *Corregir y reenviar*.
6. **Jefatura:** aprueba el gasto.
7. **Finanzas:** registra el pago (con confirmación) y luego exporta el CSV.
8. **Muestra el historial** en el detalle: aparecen todos los pasos con sus colores.

**Bonus:** intenta registrar la misma boleta dos veces para mostrar el bloqueo de duplicados.

---

# PARTE 2 · Mapa de ubicaciones en el código

## 7. "Muéstrame dónde…" — tabla rápida

### Validaciones (lógica desacoplada)
| Qué | Archivo : línea |
|---|---|
| Todas las reglas del gasto | `domain/GastoValidator.kt:69` → `validar()` |
| Tope por categoría | `domain/GastoValidator.kt:83` |
| Plazo de 30 días | `domain/GastoValidator.kt:54` (constante) y `:92` (regla) |
| Motivo obligatorio al observar o rechazar | `domain/GastoValidator.kt:114` → `validarRevision()` |
| Validación del login | `domain/LoginValidator.kt:12` |
| Topes de cada categoría | `domain/Modelos.kt:11` → `enum class Categoria` |
| ViewModel llamando al validador | `ui/screens/form/GastoFormViewModel.kt:108` → `guardar()` |
| Revalidación en vivo al escribir | `ui/screens/form/GastoFormViewModel.kt:148` → `actualizar()` |
| Campo con ícono y mensaje de error | `ui/components/ValidatedTextField.kt:39` |
| Mensaje de error animado | `ui/components/ValidatedTextField.kt:100` → `MensajeError()` |
| Tests de las reglas | `app/src/test/.../GastoValidatorTest.kt` y `FlujoAprobacionTest.kt` |

### Flujo de aprobación y roles
| Qué | Archivo : línea |
|---|---|
| Qué puede hacer cada rol | `domain/FlujoAprobacion.kt:14` → `accionesPermitidas()` |
| Quién puede corregir | `domain/FlujoAprobacion.kt:25` |
| Qué gastos ve cada rol | `domain/FlujoAprobacion.kt:39` |
| Qué decisiones piden confirmación | `domain/FlujoAprobacion.kt:35` |
| Consulta distinta según el rol | `ui/screens/home/HomeViewModel.kt:61` (`flatMapLatest`) |
| Validar y confirmar una decisión | `ui/screens/detail/DetalleViewModel.kt:67` → `solicitar()` |
| Doble verificación antes de aplicar | `ui/screens/detail/DetalleViewModel.kt:90` |
| Botones generados según el rol | `ui/screens/detail/DetalleScreen.kt:200` |
| Diálogo de confirmación | `ui/screens/detail/DetalleScreen.kt:95` |

### Persistencia local (Room)
| Qué | Archivo : línea |
|---|---|
| Tabla de gastos | `data/local/GastoEntity.kt` |
| **Índice único anti-duplicados** | `data/local/GastoEntity.kt:14` |
| Tabla de historial (auditoría) | `data/local/GastoEntity.kt:46` |
| Consultas SQL (DAO) | `data/local/GastoDao.kt` (ej. `:14`, `:33`) |
| Creación de la base de datos | `data/local/AppDatabase.kt:20` |
| Guardar gasto e historial en una transacción | `data/repository/GastoRepository.kt:52` → `registrar()` |
| Corregir un gasto observado | `data/repository/GastoRepository.kt:59` |
| Cambiar estado y escribir historial | `data/repository/GastoRepository.kt:74` |
| Revisar si la boleta ya fue rendida | `data/repository/GastoRepository.kt:48` y `GastoFormViewModel.kt:121` |
| Sesión guardada | `data/session/SessionManager.kt:18` |
| Tema guardado | `data/settings/SettingsRepository.kt:22` |

### Recursos nativos
| Qué | Archivo : línea |
|---|---|
| Permisos declarados | `app/src/main/AndroidManifest.xml:6-8` |
| FileProvider (fotos y CSV privados) | `AndroidManifest.xml:30` y `res/xml/file_paths.xml` |
| **Cámara**: inicio del bloque | `ui/screens/form/GastoFormScreen.kt:120` |
| Lanzar la cámara | `ui/screens/form/GastoFormScreen.kt:122` (`TakePicture`) |
| Pedir permiso de cámara | `ui/screens/form/GastoFormScreen.kt:130` |
| Archivo donde se guarda la foto | `util/ImageStorage.kt:13` |
| **GPS**: ver sección 8 | — |
| Compartir el CSV | `util/ShareHelper.kt:11` y `ui/screens/home/HomeScreen.kt:118` |
| Generar el CSV | `domain/ErpExporter.kt:18` |

### Animaciones
| Animación | Archivo : línea |
|---|---|
| Transiciones entre pantallas | `ui/navigation/AppNavigation.kt:39` |
| Logo con rebote | `ui/screens/login/LoginScreen.kt:86` |
| Sacudida del botón ante errores | `ui/components/Animaciones.kt:15` (usada en `GastoFormScreen.kt:309`) |
| Vibración ante errores | `ui/screens/form/GastoFormScreen.kt:161` |
| Montos que cuentan hasta su valor | `ui/screens/home/HomeScreen.kt:188` |
| Ítems de la lista animados | `ui/screens/home/HomeScreen.kt:177` (`animateItem`) |
| Color de estado con transición | `ui/components/GastoUi.kt:78` → `EstadoChip()` |
| Barra de avance del formulario | `ui/screens/form/GastoFormScreen.kt:198` |

### Diseño visual
| Qué | Archivo : línea |
|---|---|
| Colores del modo claro y oscuro | `ui/theme/Color.kt` |
| Esquemas de Material 3 | `ui/theme/Theme.kt:13` (claro) y `:48` (oscuro) |
| Paleta de estados | `ui/theme/EstadoPalette.kt:40` (clara) y `:48` (oscura) |
| Aplicación del tema | `ui/theme/Theme.kt:100` → `TeqGastosTheme()` |
| Elección claro / oscuro / sistema | `MainActivity.kt:30` |
| Ícono de cada estado | `ui/components/GastoUi.kt:62` |
| Tarjeta con barra de color | `ui/screens/home/HomeScreen.kt:264` |
| Filtros con color por estado | `ui/screens/home/HomeScreen.kt:236` |
| Leyenda de estados en Ajustes | `ui/screens/settings/AjustesScreen.kt:174` |

### Arquitectura y navegación
| Qué | Archivo : línea |
|---|---|
| Dependencias de la app | `TeqGastosApp.kt:11` → `AppContainer` |
| Fábrica de ViewModels | `ui/AppViewModelProvider.kt:18` |
| Rutas | `ui/navigation/AppNavigation.kt:20` |
| Estado de Inicio (`combine`) | `ui/screens/home/HomeViewModel.kt:70` |
| Cargar un gasto para corregir | `ui/screens/form/GastoFormViewModel.kt:66` |

---

## 8. La ubicación (GPS), paso a paso

### Archivos involucrados
| Archivo | Rol |
|---|---|
| `AndroidManifest.xml:7-8` | Declara `ACCESS_FINE_LOCATION` y `ACCESS_COARSE_LOCATION` |
| `ui/screens/form/GastoFormScreen.kt:142-152` | Pide el permiso y llama al helper |
| `util/LocationHelper.kt:19` | Obtiene la coordenada del sistema |
| `ui/screens/form/GastoFormViewModel.kt:93-106` | Guarda la coordenada o el mensaje de error en el estado |
| `ui/screens/form/GastoFormScreen.kt:415` | `TarjetaUbicacion`: botón, carga y coordenadas |
| `data/local/GastoEntity.kt:25` | Columnas `latitud` y `longitud` (pueden ser nulas) |
| `ui/screens/home/HomeScreen.kt:318` | Ícono 📍 en la tarjeta si el gasto tiene ubicación |
| `ui/screens/detail/DetalleScreen.kt:256` | Botón **Ver ubicación en el mapa** (intent `geo:`) |

### Secuencia
```
1. Usuario toca "Registrar ubicación actual"         (GastoFormScreen:286)
2. Se pide el permiso de ubicación                   (GastoFormScreen:148)
      ├─ Denegado → vm.onPermisoUbicacionDenegado()  → mensaje; el gasto se puede guardar igual
      └─ Concedido ↓
3. vm.onBuscandoUbicacion()  → aparece "Obteniendo ubicación…"
4. LocationHelper.obtenerUbicacion()                 (LocationHelper:19)
      • Elige GPS si está activo; si no, la red (wifi/antenas)       (:22)
      • Android 11+: getCurrentLocation() pide una lectura nueva     (:31)
        y, si falla, usa la última conocida                          (:36)
      • Android 8-10: última conocida o requestSingleUpdate()        (:39 / :44)
      • GPS y red apagados → devuelve null
5. vm.onUbicacion(lat, lon)                          (GastoFormViewModel:95)
      ├─ null  → "No se pudo obtener la ubicación. Activa el GPS…"
      └─ ok    → se muestran las coordenadas, con una X para quitarlas
6. Al guardar, latitud/longitud van a Room junto con el gasto
7. En el Detalle, "Ver ubicación en el mapa" abre la app de mapas en ese punto
```

### Respuestas típicas sobre el GPS
- **¿Por qué la ubicación es opcional?** Porque puede no haber señal o el usuario puede negar el permiso. Lo obligatorio es la boleta; la ubicación es respaldo adicional.
- **¿Por qué `LocationManager` y no Google Play Services?** Viene incluido en Android y no agrega dependencias. Funciona incluso en emuladores sin Google Play.
- **¿Por qué el permiso se pide al tocar el botón y no al abrir la app?** Es buena práctica: el usuario entiende para qué se usa, y hay más probabilidad de que lo acepte.
- **¿Por qué se piden FINE y COARSE juntos?** Desde Android 12 el usuario puede elegir "ubicación aproximada". El código acepta cualquiera de los dos permisos.
- **¿Cómo lo pruebo en el emulador?** En los tres puntos (⋯) del emulador, entra a *Location*, elige un punto y toca *Set location*.
- **¿Por qué el permiso se pide en la pantalla y no en el ViewModel?** Pedir permisos necesita la Activity. El ViewModel no debe tener referencias a la Activity o al Context (provocaría fugas de memoria), así que solo recibe latitud y longitud.
