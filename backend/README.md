# TeqGastos · Backend (microservicios)

Un solo proyecto Maven con los dos microservicios de TeqGastos como módulos.
Se abren juntos en IntelliJ y se levantan con un doble clic.

```
backend/
├── pom.xml                       Proyecto padre (Spring Boot 3.4 · Java 17)
├── ms-usuarios/                  Login por rol y CRUD de usuarios   → puerto 8081 · BD teqgastos_usuarios
├── ms-gastos/                    Gastos, flujo de aprobación,       → puerto 8082 · BD teqgastos_gastos
│                                 historial y exportación CSV
├── iniciar-microservicios.bat    Compila y levanta los dos
├── detener-microservicios.bat    Los apaga
├── probar-microservicios.bat     Ejecuta las pruebas unitarias
└── scripts/entorno.bat           Busca Java y Maven (lo usan los otros .bat)
```

## Cómo ejecutarlo

1. En **XAMPP**, presiona **Start** en **MySQL**.
2. Haz doble clic en **`iniciar-microservicios.bat`**. Este archivo:
   - busca un Java 17 o superior (usa el de Android Studio o IntelliJ si no tienes otro);
   - busca Maven. Si no está instalado, usa el de IntelliJ o descarga uno portable la primera vez;
   - verifica que MySQL esté encendido;
   - compila los dos microservicios;
   - abre **ms-usuarios** en su propia ventana y espera a que responda;
   - abre **ms-gastos** en otra ventana (ms-gastos consulta a ms-usuarios);
   - muestra la **IP del PC** para configurarla en la app y abre Swagger.
3. Para apagarlos: **`detener-microservicios.bat`**, o cierra sus dos ventanas.

La primera vez tarda unos minutos, porque descarga las dependencias. Las siguientes, unos segundos.

## Usuarios de prueba

Se crean solos la primera vez que arranca ms-usuarios. La contraseña de todos es **clave123**.

| Correo | Rol |
|---|---|
| tecnico@teqmed.cl | TECNICO |
| ana@teqmed.cl | TECNICO |
| jefe@teqmed.cl | JEFATURA |
| finanzas@teqmed.cl | FINANZAS |

## Endpoints

Documentación interactiva:
- ms-usuarios: http://localhost:8081/swagger-ui.html
- ms-gastos: http://localhost:8082/swagger-ui.html

**ms-usuarios (8081)**

| Método | Ruta | Uso |
|---|---|---|
| POST | /api/auth/login | Login con correo, contraseña y rol |
| GET | /api/usuarios · /api/usuarios/{id} · /api/usuarios/email/{email} | Consultar usuarios |
| POST | /api/usuarios | Crear usuario |
| PUT | /api/usuarios/{id} | Actualizar usuario |
| DELETE | /api/usuarios/{id} | Eliminar usuario |

**ms-gastos (8082)**

| Método | Ruta | Uso |
|---|---|---|
| GET | /api/gastos?tecnico=&estado= | Listar (filtros opcionales) |
| GET | /api/gastos/{id} · /api/gastos/{id}/historial | Detalle e historial |
| POST | /api/gastos | Crear (valida tope, plazo y boleta duplicada → 409) |
| PUT | /api/gastos/{id}?autor= | Corregir un gasto observado |
| PATCH | /api/gastos/{id}/estado | Aprobar, observar, rechazar o pagar |
| DELETE | /api/gastos/{id}?autor= | Eliminar un gasto pendiente u observado |
| GET | /api/gastos/exportar | CSV para el ERP |

## Pruebas

Doble clic en **`probar-microservicios.bat`** (no necesita MySQL). Prueba los servicios, las reglas de negocio y los controladores de ambos microservicios.
En IntelliJ también puedes hacer clic derecho en el proyecto → *Run 'All Tests' with Coverage*.

## Abrir en IntelliJ

*File → Open* → selecciona la carpeta **`backend`** (la que tiene el `pom.xml` padre). IntelliJ carga los dos módulos.
Para ejecutarlos desde ahí, usa `MsUsuariosApplication` y luego `MsGastosApplication`.

## Problemas comunes

| Síntoma | Solución |
|---|---|
| `Communications link failure` | MySQL de XAMPP no está encendido |
| `Access denied for user 'root'` | Escribe tu contraseña de MySQL en `spring.datasource.password`, dentro de `src/main/resources/application.properties` de cada módulo |
| `Port 8081 was already in use` | Ya estaba corriendo: usa `detener-microservicios.bat` y vuelve a iniciar |
| ms-gastos responde 503 | ms-usuarios está apagado |
| La app del teléfono no conecta | Teléfono y PC en la misma Wi-Fi; usa la IP que muestra el `.bat` y permite Java en el Firewall de Windows |
