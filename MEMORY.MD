# MEMORY

## Estado actual (2026-11-25)
- Spec activa: `Coinciliador/specs/001-subida-archivos-csv/` (spec y plan aprobados).
- Tareas: 22 de 22 hechas. El diseño (T21) lo hizo la sesión "Front Worktree" y está en main, junto con toda la spec 002 (be26808).
- `./mvnw test` en verde (246 tests, specs 001 y 002) con T22 cerrada.
- Validación del 2026-11-25: **spec NO cumplida**. RF-18 (fechas) corregido: todas en dd/mm/aa (T24, `FechaExcelHelper`; las fechas de un CSV son texto y no se tocan). RF-8 corregido en T25 (se rechazan los bytes de control, no solo 0x00). Queda RNF-4 (páginas de error Whitelabel en inglés). `./mvnw test` en verde (276 tests). Después repetir `/sdd-validate`. Para probar la app: `--server.address=127.0.0.1`.

## Decisiones
- 2026-11-26: app local sin base de datos (decisión del usuario); se quitaron `spring-boot-docker-compose` y `compose.yaml`.
- `CargaController` lee la carga con `ICargaService.cargaActual()` (no toca el repositorio) y la plantilla usa `fragmentos/tarjeta-lugar.html`. Sin Spring Security no hay protección CSRF.
- Multipart: 30 MB por archivo y petición, umbral de disco 31 MB (D4). Además `server.tomcat.max-swallow-size=-1`: sin eso Tomcat corta la conexión con un archivo de más de 30 MB. `ArchivoMuyGrandeTest` lo prueba con un socket que envía todo antes de leer, como un navegador (el `HttpClient` de Java no detectaba el corte; MockMvc tampoco).
- `PantallaCargaMapper` arma un `PantallaCargaDto` con dos `LugarVistaDto` (estado como enum `Estado`: VACIO, RECHAZADO, PENDIENTE_DE_HOJA, VALIDO). Todos los textos al usuario salen de `MensajeCarga`, incluidos los fragmentos de "qué falta" (M9–M11, en el catálogo de la spec): el mapper solo los completa, los une y pone la mayúscula (el usuario pidió tenerlos en un solo lugar). M7 usa la huella de cualquier lugar con archivo, incluso pendiente de hoja.
- `elegirHoja` relee los bytes guardados con `ILectorExcelService.resumirHoja`; si la hoja supera 100.000 filas el lugar queda `Rechazado(M4)` (RF-7). `confirmar` usa `Carga.ambosValidos()`. `ILectorExcelService` ahora tiene dos métodos: en tests ya no se puede simular con una lambda (usar una subclase anónima de `LectorExcelService`).
- `CargaService.subir` captura `ArchivoRechazadoException` y guarda `Rechazado(nombre, mensaje)`; `registrarRechazo` es para M1 y M2, que detecta Bean Validation antes de leer el archivo. `ICargaService` se completa en T15 con elegir hoja y confirmar.
- `Carga` es un record inmutable (cada cambio devuelve una nueva); `CargaEnMemoriaRepository` guarda la referencia con métodos `synchronized`. `guardar` ya borra la confirmación, por eso no hay un `desconfirmar()` aparte (el pseudocódigo del plan lo menciona, pero sobra). `tipoActivo()` devuelve `Optional<TipoConciliacion>` (vacío hasta elegir tipo), igual que `TipoConciliacion.deSlug`.
- `LectorExcelService` arma el `Resumen` con `DataFormatter(es-AR)` (columnas alineadas desde A). De una fórmula se muestra el resultado guardado (`getCachedFormulaResultType`), porque `DataFormatter` sin evaluador devuelve el texto de la fórmula. Hoja de gráfico: queda afuera porque no tiene filas, pero no hay test (POI 5.5.1 no permite crear una).
- `LectorExcelService.abrir(byte[])` es de paquete y devuelve un `Workbook` POI que quien lo llama debe cerrar; la interfaz `ILectorExcelService` expone `leer` y `resumirHoja`, sin tipos de POI. M6 sale de `EncryptedDocumentException`; cualquier otra falla de POI al abrir es M5.
- Los lectores lanzan `ArchivoRechazadoException` y no devuelven el rechazo: `CargaService` (T14) lo atrapa y arma el estado `Rechazado`. `LectorCsvService.leer` devuelve `EstadoLugar.Valido`. No se propaga la causa de la excepción de Commons CSV (puede traer datos del archivo, RNF-3).
- `FabricaArchivosPrueba` (en `src/test/.../helper/`) tiene `csv(...)`, `filasFicticias(n)`, `xlsx(armado)`, `xls(armado)`, `hojaConDatos`, `hojaVacia`, `xlsxMinimo()`, `xlsMinimo()` y los cifrados; T11 le suma fórmulas, combinadas y filas ocultas.
- Las restricciones `@ExtensionPermitida` y `@TamanoMaximo` llevan como mensaje el código `"M1"`/`"M2"` (una anotación no admite el texto del enum); el controlador lo traduce con `MensajeCarga.valueOf`. Sin archivo (`null`) la extensión falla con M1.
- `SeparadorHelper`: el puntaje de un separador es cuántas líneas repiten su misma cuenta (>0); no se maneja un campo entrecomillado que cruce líneas (el lector CSV de T8 parsea con Commons CSV igual).
- `AcumuladorFilas` es la única clase con estado del paquete helper (una instancia por lectura); las filas vacías no cuentan para el límite de 100.000 y la vista previa guarda las 10 primeras filas con datos.
- 22 tareas en 3 bloques (A núcleo, B lectura de archivos, C web e interfaz) en vez de partir la spec.
- Datos de prueba siempre ficticios y generados por código (RNF-6).
- El recorte de celdas usa "…" (un solo carácter, U+2026), no tres puntos: así la celda mide exactamente 50.

## Errores a evitar
- Toda lectura de un Excel pasa por `LectorExcelService.conLibro`: POI puede fallar recién al leer una celda y eso debe ser M5. Sin esa captura salía un error 500 y la excepción quedaba en los registros (RNF-3).
- `ArchivoCargado` lleva un `byte[]`: dos records con arreglos iguales no son `equals`. En los tests guardar y comparar la misma instancia, no crear otra con el mismo contenido.
- D8 revisado en T12: un xlsx de 100.000 filas x 3 columnas (2 MB) tardó de 6 a más de 10 s con la API normal de POI (abrir el libro solo ~5 s; sin problemas de memoria). Decisión del usuario: mantener la API normal y subir el límite del test a 30 s. Un xlsx de 10 MB (el máximo) puede tardar bastante más: si molesta en el uso real, pasar a lectura en streaming. Crear el libro en el test tarda 16-21 s.
- `DataFormatter.formatCellValue` sin `FormulaEvaluator` devuelve el texto de la fórmula, no su resultado: para fórmulas leer el valor guardado.
- `String` es inmutable: `substring` devuelve un texto nuevo, hay que usar el `return`.
- Revisar que el test pase con `./mvnw test` antes de marcar una tarea `[x]`.

## Spec 002 (sesión "Front Worktree")
- Mergeada en main. La rama temporal `tipo-conciliacion-para-001` se puede borrar. El texto del botón de archivo ("Choose File") es nativo del navegador y sigue su idioma.
- 2026-11-26: **cerrada (T10), estado "implementada"**; el cierre y el arreglo de RF-11 (sesión solo en cookie) están en `worktree-front`, falta llevarlos a main. Aceptado: páginas de error y selector de archivos en inglés. Sin decidir (requiere `/sdd-change`): `GET /conciliacion/{slug}` da 405; subir sin tipo elegido pierde el archivo al elegirlo.
- Error a evitar: MockMvc no reproduce la reescritura de URL (`;jsessionid`); las redirecciones con *flash* se prueban con servidor real (`TipoInexistenteSinCookieTest`).

## Spec 003 (tipos de comprobante)
- 2026-11-26: **aprobada** (`Coinciliador/specs/003-tipos-comprobante/`). Catálogo interno de tipos de ARCA y reconocimiento de código o abreviatura. Anexo A aprobado: 121 tipos de la tabla del Libro IVA Digital (PDF "Tablas del SISTEMA" de arca.gob.ar) y 125 abreviaturas. Plan aprobado (catálogo en `resources/catalogo/tipos-comprobante.tsv`, validado al arrancar; un test lo compara con el anexo A del `spec.md`). `tasks.md`: **T1 a T9 hechas**. 2026-11-30: validada y en estado **"implementada"** (`./mvnw test` en verde, 397 tests). Siguiente paso: la próxima spec de la conciliación de ventas (leer el §9 del plan: necesita el texto completo de las celdas).
- T9 (decisión del usuario: el código cumple la spec): `normalizar` conserva toda letra y dígito y solo quita acento agudo y diéresis. Efectos: "Nº" no coincide con los nombres con "N°"; "Fàct A" no se reconoce; "²" y "½" separan.
- El `if` de forma vacía del plan §3.2 no está: RF-2 impide la clave "".
- Código-guion-texto acepta solo `-`, `–` y `—` (plan §3.2); U+2010, U+2011 y U+2212 quedan no reconocidos. Ampliarlo va primero al plan.
- `NoReconocido.toString()` incluye el valor original: nunca registrar el resultado en logs (RNF-3).
- 2026-11-30 (decisión del usuario): un catálogo sin tipos no deja arrancar la aplicación (guarda en el repositorio; `./mvnw test` en verde, 321 tests). Un `.tsv` mal codificado sí arranca: solo lo detecta el test contra el anexo A.- Decisiones: fuente = tabla del Libro IVA Digital; los signos separan palabras (así "FC E" ≠ "FCE"); en "1 - Factura A" código y texto deben ser del mismo tipo; sin límite de tiempo; valor de más de 100 caracteres = no reconocido.

## Pendientes a futuro (no implementar sin spec y aprobación)
- **Seguridad del catálogo `tipos-comprobante.tsv`** (pedido del usuario, 2026-11-26): protegerlo de ataques externos. Hoy no se publica por HTTP y solo se valida RF-2 al arrancar. Va junto con el pendiente de Spring Security. Detalle en el §9 del plan 003.
- **Spring Security** (pedido del usuario, pensando en escalar): hoy no hay protección CSRF ni login, y cualquiera que llegue al puerto ve la carga. Es una dependencia nueva: requiere aprobación (constitución, regla 1), spec propia y su tutorial en `docs/librerias/`. Mientras tanto la app escucha en todas las interfaces de red; fijar `server.address=127.0.0.1` la limitaría a la propia PC.
