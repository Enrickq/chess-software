# chess-software

Proyecto de Ingeniería de Software II: sistema de salas de ajedrez.

## Inicio rápido

Con JDK 27 y Maven, ejecuta estos tres pasos desde la raíz del repositorio.

1. Compila y ejecuta las pruebas con `mvn clean verify`.
2. En una terminal, arranca el servidor.

   ```text
   java -jar target/chess-software-1.0.0.jar --host 127.0.0.1 --port 8080 --data data
   ```

3. En otras dos terminales, abre un cliente por jugador. Usa un archivo distinto para cada uno.

   ```text
   java -cp target/chess-software-1.0.0.jar software.ulpgc.chess.frontend.infrastructure.FrontendMain --server http://127.0.0.1:8080 --session-file data/ana.chess-session
   java -cp target/chess-software-1.0.0.jar software.ulpgc.chess.frontend.infrastructure.FrontendMain --server http://127.0.0.1:8080 --session-file data/luis.chess-session
   ```

En Ana, crea una sala y copia su código. En Luis, pega el código y pulsa **Unirme**. Para volver después de cerrar
uno de los clientes, ejecútalo con su mismo archivo y pulsa **Reanudar partida**. Si 8080 está ocupado, usa otro
puerto en el servidor y en ambos clientes. [Configuración y opciones de ejecución](#ejecutar-las-dos-aplicaciones)

## Arquitectura del sistema

```mermaid
flowchart LR
    subgraph Frontend["Frontend de escritorio"]
        UI["ChessPanel y BoardPanel"] --> Controller["ChessController"]
        Controller --> ClientPort["Puerto ChessService"] --> ClientHttp["HttpChessService"]
        Controller --> LocalPort["Puerto SessionStore"] --> LocalFile["FileSessionStore<br/>Perfil privado opcional"]
    end
    subgraph Backend["Backend Java"]
        ServerHttp["HttpChessServer"] --> Input["Puerto ChessUseCases"] --> Service["ChessService"]
        Service --> Domain["Dominio y MoveRules"]
        Service --> Output["Puerto RoomRepository"] --> Repository["FileRoomRepository"]
    end
    ClientHttp <-->|"HTTP y contrato Properties UTF-8"| ServerHttp
    Repository --> Database[("Archivos .room")]
```

El contrato compartido define `RoomView`, `SessionView`, `MoveView` y `PresenceView`. El backend valida
la identidad, el turno y las jugadas, y registra el estado de cada sala. El frontend usa un puerto distinto para
su perfil opcional, que guarda la credencial local de la última sala. Los [casos de uso del backend](#casos-de-uso-del-backend),
los [casos de uso del frontend](#casos-de-uso-del-frontend) y las [rutas HTTP](#rutas-y-mensajes) detallan las clases.

## Aportación propia

El modo espectador permite seguir una partida sin ocupar una plaza. Su histórico interactivo permite volver
a cualquier movimiento sin cambiar la partida en directo. Se puede girar el tablero para verla desde el lado de
cualquiera de los jugadores y copiar su FEN para compartir exactamente la posición que se está comentando.
La reproducción y el cambio de orientación pertenecen al cliente. El servidor aporta el histórico común
y valida los cambios de la partida. La [captura del recorrido manual](docs/images/manual-02-history.png) muestra
la consulta del histórico desde la ventana de un espectador.

## Evidencias de la entrega

Estas imágenes muestran la interfaz Swing de la sesión 18 con datos del backend local. El caso de integración
las exporta en modo headless. El [registro final](docs/FINAL_VERIFICATION.md) recoge la compilación en un clon
limpio, el reinicio del servidor y la recuperación de una plaza. Las [capturas de escritorio del recorrido anterior](#capturas-manuales-del-recorrido)
siguen enlazadas con la versión en que se tomaron.

**Sala creada.** Ana tiene el código y espera a que se una Luis.

![Sala creada con código disponible](docs/images/final-01-room.png)

**Tablero en directo.** Ana y Luis han jugado cuatro medias jugadas.

![Tablero en directo con los dos jugadores](docs/images/final-02-board.png)

**Histórico.** Un espectador revisa la posición tras la segunda media jugada.

![Histórico de una partida desde el modo espectador](docs/images/final-03-history.png)

## Material de partida

Se amplían el modelo del tablero y los puertos trabajados en clase. Cada sesión integra una parte del sistema y
comprueba su comportamiento mediante pruebas.

## Estado actual

El proyecto incluye el modelo inmutable del tablero, la lectura y escritura de posiciones FEN y un servicio de reglas
para movimientos ordinarios. También incorpora el contrato compartido de datos y los casos de uso del backend
para crear salas, unir jugadores, consultar partidas, mover y abandonar. FileRoomRepository añade el almacenamiento
de salas y movimientos en archivos y su recuperación al construir un nuevo servicio. HttpChessServer expone los
casos de uso mediante HTTP y BackendMain permite arrancar el backend de forma independiente. El frontend incorpora
su controlador de aplicación para gestionar salas, sesiones locales y la reproducción del histórico.
HttpChessService implementa su puerto de salida y permite comunicarse con el backend mediante HTTP. FrontendMain
compone el cliente de escritorio con ChessPanel y BoardPanel para jugar, observar y recorrer el histórico.

- Board, Square, Piece, Color, File y Rank representan el tablero.
- Position combina un tablero con su estado.
- State contiene turno, derechos de enroque, casilla objetivo al paso y contadores.
- Los puertos definen las operaciones de lectura y escritura.
- Los adaptadores FEN implementan las conversiones.
- MoveRules valida movimientos y devuelve una nueva Position.
- El paquete contract define los datos de intercambio y su conversión a texto.
- ChessService implementa el puerto ChessUseCases y coordina salas y partidas.
- RoomRepository define el almacenamiento que necesita el servicio.
- FileRoomRepository implementa ese puerto mediante archivos de sala con formato versionado.
- BackendFactory compone el servicio con el repositorio recibido y los adaptadores FEN.
- HttpChessServer transforma peticiones HTTP en llamadas al puerto ChessUseCases.
- BackendMain configura y conecta el repositorio, el servicio y el servidor.
- ChessController coordina las acciones del frontend mediante su propio puerto ChessService.
- HttpChessService implementa ese puerto mediante HttpClient y el contrato Properties UTF-8.
- BoardPanel dibuja el tablero y comunica las casillas seleccionadas.
- ChessPanel presenta las acciones y consume futuros mediante whenCompleteAsync en el hilo de Swing.
- FrontendMain compone y abre la aplicación Swing.

FenPositionDeserializer compone los deserializadores de tablero y estado mediante interfaces.

EndToEndTest incorpora un recorrido automatizado de salas, movimientos, histórico y recuperación con servidor
HTTP local y archivos reales. Las vistas Swing de esos estados se renderizan sin abrir ventanas interactivas.
La sesión 12 mantiene la asincronía HTTP mediante CompletableFuture hasta la publicación del estado y su consumo
en la interfaz; el recorrido manual y sus resultados se documentan por separado. La sesión 13 condiciona los controles
de movimiento al turno propio y conserva el abandono durante el turno rival. La sesión 14 permite copiar el FEN
de la posición visible y girar el tablero desde el directo o el histórico. La sesión 15 añade búsqueda
por nombre de jugador o código de sala y un filtro por estado.
La sesión 16 muestra la actividad reciente del rival y avisa cuando dejan de llegar sus consultas.
La sesión 17 permite recuperar la última plaza desde un perfil local al reabrir el cliente.

## Serialización FEN

Se han incorporado estos adaptadores:

- FenBoardDeserializer.
- FenBoardSerializer.
- FenStateDeserializer.
- FenPositionDeserializer.
- FenPositionSerializer.

FenBoardDeserializer admite el campo tablero o un FEN completo, ignorando los metadatos. FenPositionDeserializer
requiere los seis campos. FenStateDeserializer recibe los cinco campos posteriores al tablero.

La conversión comprueba la estructura del tablero, los símbolos de piezas y los valores de los campos de estado.
No comprueba toda la legalidad de una posición; la validación de movimientos pertenece a MoveRules.

## Reglas de movimiento

Board.move realiza un cambio estructural del tablero. MoveRules separa las reglas de juego de esa representación.

MoveRules comprueba el turno, la existencia de la pieza de origen, la geometría de cada pieza, los obstáculos y las
capturas. Rechaza capturas de piezas propias o del rey y movimientos que dejen al rey del jugador en jaque.
Permite la promoción a dama, torre, alfil o caballo del mismo color; la opción predeterminada es dama.

Cada movimiento aceptado produce otra Position y actualiza el turno, los contadores FEN, los derechos de enroque
afectados y la casilla objetivo al paso.

Alcance actual: movimientos ordinarios, detección de jaque y promoción. El enroque y la captura al paso se rechazan,
aunque sus campos de estado se mantienen. No hay adjudicación automática por mate o tablas ni validación completa
de la legalidad de posiciones FEN arbitrarias.

## Contrato compartido

El paquete `software.ulpgc.chess.contract` contiene datos de intercambio independientes del modelo de dominio,
la interfaz gráfica y los adaptadores de red.

| Tipo | Contenido |
|---|---|
| MoveView | number, from, to, promotion, player, fen y at: información de un movimiento. |
| RoomView | id, white, black, status, fen, version, createdAt y moves: información pública de una sala. |
| SessionView | room, token y color: respuesta destinada al jugador al crear o unirse a una sala. |
| PresenceView | Sala y estado de actividad del rival para la consulta autenticada de un jugador. |
| WireCodec | Conversión entre estos datos y texto con formato Properties. |

Los tres tipos de datos son records. RoomView realiza una copia defensiva de la lista de movimientos.
RoomView no contiene credenciales; el token pertenece a SessionView y no debe incluirse en las consultas públicas.
La creación de sesiones y su autorización se realizan en los casos de uso del backend. Los tokens no deben
publicarse en las consultas de salas ni en registros de diagnóstico.

### Formato de los mensajes

- Una sala usa las claves `id`, `white`, `black`, `status`, `fen`, `version`, `createdAt` y `moves.count`.
- Cada movimiento usa el prefijo `move.N.`, empezando por cero, seguido de `number`, `from`, `to`, `promotion`,
  `player`, `fen` y `at`.
- Una sesión añade `token` y `color` a los campos de la sala.
- Una respuesta de presencia añade `opponentPresence` a los campos de la sala. Sus valores son
  `UNKNOWN`, `CONNECTED` y `DISCONNECTED`.
- Un listado comienza con `count`. Cada sala utiliza el prefijo `room.N.` sobre las claves anteriores.
- `promotion` admite una cadena vacía cuando no hay promoción; el formato conserva cadenas vacías como valores.

WireCodec ofrece encodeRoom/decodeRoom, encodeSession/decodeSession, encodeRooms/decodeRooms y las operaciones
encodeFields/decodeFields para mapas de cadenas. Properties se ocupa del escape de caracteres especiales.
Los campos requeridos deben estar presentes; se rechazan cantidades no numéricas, negativas o superiores a 100000.
La versión se lee como long. El codec no valida reglas de ajedrez, legalidad del FEN ni toda la semántica de fechas,
colores y estados; esas comprobaciones pertenecen a las capas correspondientes.

WireCodec trabaja con String, con pruebas de nombres Unicode y caracteres de escape. FileRoomRepository convierte
el contenido entre texto y bytes mediante UTF-8; HttpChessServer aplica esa misma codificación a los mensajes HTTP.
Properties.store añade un comentario con fecha; la equivalencia se comprueba recuperando los datos, sin exigir
que el texto generado sea idéntico.

El formato Properties es una decisión de este proyecto. Se conserva FEN para representar las posiciones.
Los casos de uso del backend, el adaptador de archivos, el servidor HTTP y el controlador del frontend utilizan
este contrato. HttpChessService permite conectar el controlador del frontend con el servidor mediante HTTP.
Las operaciones pueden comprobarse sin una interfaz gráfica.

## Casos de uso del backend

El paquete `backend` incorpora la coordinación de salas y partidas. El servicio depende de interfaces para
consultar y guardar las salas y para convertir las posiciones FEN; las reglas del ajedrez siguen en MoveRules.
FileRoomRepository incorpora el almacenamiento en disco y HttpChessServer el acceso mediante HTTP.
HttpChessService implementa el cliente de comunicación del frontend mediante su puerto de servicio.

### Responsabilidades y composición

| Tipo | Responsabilidad |
|---|---|
| ChessUseCases | Puerto de entrada: listar, consultar, crear sala, unirse, mover y abandonar. |
| ChessService | Implementa ChessUseCases y coordina las operaciones, su autorización y sus cambios de estado. |
| RoomRepository | Puerto de salida con findAll y save para recuperar y guardar StoredRoom. |
| StoredRoom | Record interno con la vista de sala y los hashes de las credenciales de ambos jugadores. |
| ChessException | Distingue datos inválidos, falta de autorización, sala inexistente y conflictos de partida. |
| RepositoryException | Comunica un fallo del repositorio al caso de uso. |
| BackendFactory | Compone ChessService con un RoomRepository recibido y los adaptadores FEN concretos. |

La sesión 05 incorporó estos siete archivos de producción y ChessServiceTest. Los puertos expresan las operaciones
necesarias; BackendFactory conecta las implementaciones por composición. ChessService recibe RoomRepository,
PositionSerializer y PositionDeserializer, y utiliza MoveRules para validar los movimientos. No conoce rutas de
archivos, peticiones HTTP ni componentes gráficos.

MemoryRepository es únicamente un doble definido dentro de ChessServiceTest. Conserva datos en memoria y permite
simular un fallo al guardar. Sirve para probar el servicio sin disco ni red; no constituye almacenamiento persistente
ni un adaptador de producción. FileRoomRepository aporta ahora la implementación de almacenamiento en disco.
BackendMain y HttpChessServer permiten ejecutar y consultar el backend. FrontendMain compone la interfaz gráfica
con el controlador y el adaptador HTTP.

### Salas, autorización y versiones

Al crear una sala, el jugador ocupa blancas y recibe una SessionView con su token. La sala comienza en WAITING,
con la posición inicial y versión cero. Un segundo jugador con otro nombre puede ocupar negras; la sala pasa a
ACTIVE. Una sala completa no admite otro jugador.

El servicio genera credenciales aleatorias. StoredRoom conserva sus hashes SHA-256; las consultas get y list
exponen únicamente RoomView, sin tokens ni hashes. La SessionView destinada al jugador contiene el token que
necesitará para mover o abandonar. No se han implementado cuentas de usuario ni contraseñas.

Mover y abandonar requieren una credencial válida y la versión vigente de la sala. Una versión desfasada se rechaza
para evitar aplicar una orden a un estado que ya ha cambiado. Cada cambio aceptado después de la creación incrementa
la versión. Para mover, la partida debe estar ACTIVE, debe corresponder el turno al jugador y MoveRules debe aceptar
la jugada. Cada movimiento añade su posición FEN, jugador y fecha al histórico.

Los métodos del servicio sincronizan las operaciones dentro de una misma instancia. Primero se llama a
RoomRepository.save y sólo después se publica la nueva sala en su estado en memoria. Si guardar falla, no se publica
el cambio. Esta coordinación no implica bloqueo entre varios procesos ni una transacción de base de datos.

La evolución implementada es WAITING -> ACTIVE -> WHITE_WON o BLACK_WON. El estado final se obtiene por abandono:
si abandonan blancas, ganan negras; si abandonan negras, ganan blancas. El abandono requiere una partida activa y una
versión vigente, pero puede solicitarse fuera del turno propio. El histórico se conserva. No hay adjudicación
automática por mate, ahogado o tablas.

## Persistencia de salas en archivos

La sesión 06 incorpora FileRoomRepository y FileRoomRepositoryTest. FileRoomRepository es un adaptador de salida
que implementa RoomRepository: el servicio conserva su dependencia de la interfaz y puede recibir este repositorio
mediante BackendFactory. El almacenamiento se realiza en archivos, sin una base de datos SQL.

El constructor recibe un Path, lo convierte en una ruta absoluta normalizada y crea el directorio si es necesario.
La ubicación se proporciona por composición; BackendMain la configura mediante la opción --data.
Las pruebas usan directorios temporales de JUnit mediante @TempDir.

### Formato y escritura

Cada sala ocupa un archivo con el nombre de su identificador UUID seguido de `.room`. El contenido es texto
Properties codificado en UTF-8. El formato incluye `schema=1`, la RoomView serializada en el campo `room` y los
campos internos `whiteTokenHash` y `blackTokenHash`. Se guardan los hashes, no los tokens entregados a los jugadores.
El archivo conserva los jugadores, estado, versión, fecha de creación, posición FEN e histórico de movimientos.

save valida la sala y construye el contenido completo. Después crea un archivo temporal en el mismo directorio,
escribe todos los bytes mediante FileChannel y llama a force(true). Finalmente sustituye el archivo de la sala con
ATOMIC_MOVE y REPLACE_EXISTING. Si el sistema de archivos no permite la sustitución atómica, se comunica el error
mediante RepositoryException; no se utiliza una copia no atómica como alternativa.

Esta estrategia fuerza el contenido del temporal y realiza la sustitución atómica del archivo. No incluye forzar
el directorio padre ni acredita la recuperación ante cualquier fallo de hardware o corte de energía. El servicio
publica el nuevo estado en memoria únicamente después de que save haya terminado correctamente.

### Recuperación y comprobaciones

findAll recorre los archivos terminados en `.room`, comprueba su tamaño y exige la versión de formato 1. Los
archivos temporales `.tmp` no se interpretan como partidas. Cada archivo de sala admite como máximo 16 MiB,
tanto al escribirlo como al recuperarlo.

La recuperación valida el UUID y su coincidencia con el nombre del archivo, los nombres de jugadores, los estados
admitidos, las fechas como instantes, los hashes y la relación entre versión, estado y número de movimientos.
También comprueba que una sala WAITING no tenga segundo jugador ni movimientos.

Para comprobar el histórico, parte de Position.initial y reproduce sus movimientos con MoveRules. Revisa el orden,
las casillas, la promoción, el jugador y la fecha de cada movimiento. La posición FEN calculada debe coincidir con
la guardada en cada paso y con la posición final de la sala. Así se detectan históricos o posiciones incoherentes
con las reglas implementadas.

Si un archivo está corrupto, tiene un formato desconocido o contiene datos incoherentes, la carga se detiene con
RepositoryException. El archivo se conserva para revisarlo; no se descarta la partida silenciosamente ni se borra
el archivo dañado. Un temporal que haya quedado de una escritura interrumpida no sustituye al archivo confirmado.

### Alcance de la coordinación

Se debe utilizar un único servicio activo, en un único proceso, por directorio de partidas. La sincronización de
los métodos pertenece a cada instancia; no hay un bloqueo compartido entre instancias o procesos que permita
utilizar el mismo directorio simultáneamente. Las salas se recuperan al crear el servicio; los cambios externos
en los archivos no se recargan automáticamente mientras está funcionando.

La persistencia se integra con BackendMain y HttpChessServer. El cliente Swing accede mediante HttpChessService;
no consulta ni escribe directamente los archivos de partidas.

## API HTTP y arranque del backend

La sesión 07 incorpora HttpChessServer, BackendMain y HttpChessServerTest, además del manifiesto ejecutable del
JAR y el script opcional scripts/backend.ps1. HttpChessServer es el adaptador de entrada: transforma las peticiones
HTTP en operaciones del puerto ChessUseCases y convierte sus resultados y errores en respuestas. La autorización,
los turnos y los cambios de partida permanecen en ChessService.

BackendMain compone FileRoomRepository, el servicio obtenido mediante BackendFactory y HttpChessServer. El backend
puede ejecutarse como proceso independiente y recibir peticiones de HttpChessService desde el cliente Swing.

### Rutas y mensajes

La dirección predeterminada es `http://127.0.0.1:8080`. Los cuerpos se representan como texto Properties en UTF-8;
las respuestas usan `Content-Type: text/plain; charset=UTF-8`. Los clientes deben enviar el texto con esa misma
codificación. No se utiliza JSON ni un formulario URL-encoded.

| Método y ruta | Campos del cuerpo | Respuesta correcta |
|---|---|---|
| GET /health | Sin cuerpo. | 200, con `status=ok`. |
| GET /rooms | Sin cuerpo. | 200, listado de RoomView. |
| POST /rooms | `player`. | 201, SessionView del jugador de blancas y cabecera Location de la sala. |
| GET /rooms/{id} | Sin cuerpo. | 200, RoomView con posición e histórico. |
| POST /rooms/{id}/join | `player`. | 200, SessionView del jugador de negras. |
| POST /rooms/{id}/presence | Sin campos. | 200, PresenceView con la sala y la actividad reciente del rival. |
| POST /rooms/{id}/moves | `from`, `to`, `version` y `promotion` opcional. | 200, RoomView actualizada. |
| POST /rooms/{id}/resign | `version`. | 200, RoomView con resultado por abandono. |

Las operaciones presence, moves y resign requieren una única cabecera `X-Player-Token` con la credencial recibida al crear
la sala o unirse. En moves y resign la versión se envía en el cuerpo como entero no negativo y debe coincidir con la versión actual.
Las consultas de sala y listado son públicas para quien pueda conectarse al servidor, y sus respuestas no incluyen
tokens ni hashes. Crear o unirse devuelve la SessionView destinada a ese jugador.

Las casillas se escriben como `e2` y `e4`. promotion puede ser `q`, `r`, `b` o `n`; también puede omitirse o
estar vacía. Si el movimiento alcanza la última fila y no se elige una pieza, se promociona a dama. El servicio
sigue rechazando el enroque, la captura al paso y las demás jugadas fuera del alcance implementado.

Cada cuerpo POST admite como máximo 8192 bytes. Se rechazan con 400 los cuerpos mayores, el texto UTF-8 mal
formado, los campos desconocidos para esa operación y los datos inválidos. Los errores también se expresan como
Properties y contienen una clave `error` con un mensaje.

| Código HTTP | Significado en esta API |
|---|---|
| 200 | Consulta u operación realizada correctamente. |
| 201 | Sala creada. |
| 400 | Datos incompletos o inválidos, movimiento inválido o cuerpo no admitido. |
| 403 | Credencial de jugador ausente o incorrecta. |
| 404 | Ruta o sala inexistente. |
| 405 | Método no admitido; la cabecera Allow indica los métodos de esa ruta. |
| 409 | Versión desfasada, turno incorrecto, sala completa o partida fuera del estado requerido. |
| 500 | Fallo de almacenamiento o error interno. |

### Compilar y ejecutar

El proyecto utiliza JDK 27 y `maven.compiler.release=27`. El plugin de JAR configura el manifiesto con
`software.ulpgc.chess.backend.infrastructure.BackendMain` como Main-Class.

Desde la raíz del proyecto, primero se compila y después se ejecuta el JAR:

```text
mvn clean verify
java -version
java -jar target/chess-software-1.0.0.jar --help
java -jar target/chess-software-1.0.0.jar --host 127.0.0.1 --port 8080 --data data
```

El comando java debe usar el JDK 27. Elegir ese SDK en IntelliJ no modifica por sí solo el PATH de una terminal.
Si java no se reconoce o apunta a otra versión, puede utilizarse la ruta completa a bin/java.exe del SDK configurado
en IntelliJ; en PowerShell esa ruta entre comillas se ejecuta con el operador `&`.

`--help`, utilizado solo, muestra el uso sin arrancar el servidor. El arranque admite estas opciones:

| Opción | Valor predeterminado | Función |
|---|---|---|
| --host | 127.0.0.1 | Interfaz en la que escucha el backend; por defecto sólo el equipo local. |
| --port | 8080 | Puerto entre 1 y 65535. |
| --data | data | Directorio de partidas, relativo al directorio de ejecución si no es una ruta absoluta. |

Al arrancar se recuperan las partidas del directorio indicado y se muestra la dirección del servidor y la ruta de
datos utilizada. El proceso permanece atendiendo peticiones hasta detenerlo, por ejemplo con Ctrl+C. Para recuperar
las mismas partidas en otro arranque debe utilizarse el mismo directorio. Se mantiene el límite de un único servicio
activo y proceso por directorio; el adaptador no coordina varios escritores.

El script opcional ofrece los mismos valores desde PowerShell:

```powershell
.\scripts\backend.ps1 -Port 8080 -Data data -BindAddress 127.0.0.1
```

El script cambia el directorio de trabajo a la raíz del proyecto y utiliza java desde el PATH. Si los scripts están bloqueados, se puede
usar directamente el comando del JAR; no es necesario cambiar la política de ejecución de PowerShell.

## Casos de uso del frontend

La sesión 08 incorporó el puerto `frontend.ports.ChessService`, ServiceException, ChessController y
ChessControllerTest. La sesión 12 adapta sus operaciones remotas a CompletableFuture para conservar la asincronía
desde el cliente HTTP hasta el consumo del resultado. El controlador no depende de una clase del backend.

| Tipo | Responsabilidad |
|---|---|
| frontend.ports.ChessService | Puerto de salida: devuelve CompletableFuture de listados, RoomView o SessionView para las operaciones remotas. |
| ServiceException | Comunica fallos del servicio sin exponer tipos HTTP en el puerto. |
| ChessController | Coordina las acciones y actualiza listado, sala y sesiones mediante continuaciones thenAccept. |
| ChessController.View | Instantánea con sala pública, color, directo, índice y FEN; canPlay y canResign expresan permisos distintos. |

El puerto conserva las operaciones rooms, room, create, join, move y resign. Los métodos del controlador que
consultan ese servicio devuelven CompletableFuture<Void>; ese futuro sólo termina correctamente después de
actualizar el estado correspondiente. Las operaciones locales rooms(), view(), replayAt() y live() no solicitan
la red y mantienen su resultado inmediato.

ChessController recibe el puerto por constructor. En las pruebas aisladas se compone con un doble de servicio;
FrontendMain lo compone con HttpChessService y lo entrega a ChessPanel. El llamador serializa las operaciones y
consume el estado cuando finaliza el futuro devuelto. El controlador no aporta una cola ni coordinación para
llamadores arbitrarios que modifiquen su estado simultáneamente; ChessPanel cumple ese contrato mediante busy.

### Salas, sesiones y órdenes

Crear o unirse conserva una sesión de jugador en memoria cuando llega correctamente la respuesta. La consulta de una sala
no ocupa una plaza: si el controlador conserva una sesión para ella muestra el color del jugador; si no, actúa como
espectador. Volver a abrir una sala propia reutiliza su sesión local, sin volver a solicitar el puesto de negras.
Con `--session-file`, el puerto `SessionStore` guarda también la última plaza de ese cliente. Reanudar usa
la consulta autenticada de presencia y sólo abre la partida como jugador si el backend acepta la credencial.
El archivo se lee al arrancar, antes del hilo de Swing. Al crear o unirse, la continuación asíncrona lo escribe
fuera del hilo gráfico. La vista de Swing sólo recibe el color, el estado de la sala y los datos para dibujar el tablero.

Mover y abandonar requieren una sala activa, una sesión de jugador y la vista en directo. Mover exige además
el turno propio; abandonar puede solicitarse durante el turno del rival. El controlador envía el token y la última
versión conocida mediante el puerto; la autorización final y las reglas permanecen en el backend. El token no
forma parte de ChessController.View. Un argumento local o una condición de la acción inválidos pueden provocar
una excepción antes de devolver un futuro; un fallo remoto se comunica mediante un futuro completado excepcionalmente.

### Estado actual e histórico

Sin sala abierta, la vista muestra el FEN inicial. En directo muestra la última posición recibida de la sala.
replayAt(0) selecciona la posición inicial y replayAt(n) la registrada tras el movimiento n, dentro del intervalo
disponible. La reproducción sólo cambia la vista local y bloquea las órdenes de mover y abandonar. live() vuelve
a la posición más reciente conocida.

refresh() consulta la sala abierta o actualiza el listado si aún no hay sala. Una sesión local en una sala en espera
o en juego utiliza la consulta de presencia. La selección histórica se conserva
mientras su índice siga disponible. Hasta completar correctamente la respuesta se mantiene el estado anterior;
thenAccept publica la nueva instantánea antes de que finalice el futuro del controlador. Si la operación falla,
se mantienen la última sala y la sesión local. La actividad del rival queda sin confirmar hasta una respuesta correcta.

### Permisos por turno y acción

La sesión 13 separa la posibilidad de mover de la de abandonar. View.canPlay() exige una sala ACTIVE, una sesión
de jugador, la vista en directo y que el turno del FEN coincida con su color: White con w o Black con b. El método
lee el segundo campo del FEN de la vista; si no existe un turno reconocible para ese jugador no habilita mover.
View.canResign() mantiene las condiciones de sala activa, participación y directo, sin exigir el turno propio.

| Situación de la vista | canPlay() | canResign() |
|---|---|---|
| Jugador, sala activa, directo y turno propio | true | true |
| Jugador, sala activa, directo y turno rival | false | true |
| Espectador | false | false |
| Sala en espera o partida terminada | false | false |
| Reproducción de una posición del histórico | false | false |

ChessController.move también rechaza localmente una jugada fuera de turno antes de llamar al puerto de servicio.
Es una excepción inmediata de las condiciones de la acción. resign sigue permitido durante el turno rival y no
se vincula a canPlay. La autoridad final permanece en el backend: comprueba credencial, versión, estado de la sala
y, para mover, turno y reglas. El permiso local se calcula sobre la última instantánea recibida y no sustituye
la comprobación de una versión que pudiera haber cambiado en el servidor.

ChessPanel añade busy a esos permisos: Mover, los campos Origen y Destino y la selección de piezas sólo aceptan
acciones si no hay otra operación pendiente y canPlay es true. Abandonar partida utiliza !busy y canResign, por
lo que continúa disponible durante el turno rival. Al cargar una vista se limpian la selección y ambos campos
si se pierde el permiso para mover, cambia la sala o cambia la posición FEN. Las finalizaciones siguen llegando
al hilo de Swing mediante whenCompleteAsync; el cambio no introduce esperas bloqueantes en producción.

Las pruebas de estos permisos se verificaron el 17 de noviembre de 2026. El registro y las capturas de la
sesión 12 corresponden a la versión anterior; sus resultados se conservan ligados a aquel código.

## Cliente HTTP asíncrono del frontend

HttpChessService es un adaptador de salida que implementa `frontend.ports.ChessService` mediante HttpClient del
JDK. La sesión 09 incorporó este adaptador y la sesión 12 sustituye su envío síncrono por sendAsync, conservando
el contrato de mensajes y las operaciones del sistema.

| Operación del puerto | Petición enviada |
|---|---|
| rooms | GET /rooms. |
| room | GET /rooms/{id}. |
| presence | POST /rooms/{id}/presence con la credencial del jugador. |
| create | POST /rooms con player. |
| join | POST /rooms/{id}/join con player. |
| move | POST /rooms/{id}/moves con from, to, promotion y version. |
| resign | POST /rooms/{id}/resign con version. |

El adaptador recibe la URI base y codifica los identificadores de sala para incorporarlos a la ruta. Se admiten
HTTP o HTTPS con servidor y sin credenciales incrustadas, parámetros de consulta ni fragmento. El backend del
proyecto utiliza HTTP; la configuración del cliente no añade TLS al servidor.

Los cuerpos se convierten con WireCodec a Properties UTF-8 y utilizan Content-Type text/plain;charset=UTF-8.
Las respuestas se leen como UTF-8. La credencial de mover y abandonar se envía en X-Player-Token y la versión en
el cuerpo; las consultas públicas no envían esa credencial.

### Futuros, transformación y consumo

sendAsync devuelve un CompletableFuture de la respuesta HTTP sin esperar a recibir el cuerpo en el hilo del
llamador. El adaptador comprueba la respuesta y aplica thenApply para convertir el cuerpo mediante WireCodec.
El puerto devuelve el futuro del dato que necesita la aplicación, sin exponer HttpResponse al controlador.

ChessController aplica thenAccept para publicar la sala, el listado o la sesión obtenidos. ChessPanel consume
la finalización de ese futuro mediante whenCompleteAsync y SwingUtilities::invokeLater. Así se conserva la cadena
asíncrona hasta el hilo de eventos de Swing, después de actualizar el estado de aplicación.

La producción del frontend no convierte ese flujo en una llamada síncrona con Future.get() o join(), ni coloca
un envío bloqueante dentro de otro ejecutor. Las esperas acotadas de los futuros se reservan a las pruebas JUnit;
por ejemplo, EndToEndTest espera hasta diez segundos desde su hilo de prueba antes de comprobar cada resultado.

### Esperas y errores

El constructor que recibe sólo la URI crea un HttpClient con cinco segundos de tiempo de conexión. Cada petición
establece un límite de ocho segundos. El segundo constructor admite un HttpClient proporcionado por el llamador,
que determina su configuración de conexión. Estos límites no requieren bloquear el hilo gráfico.

Una respuesta HTTP fuera del intervalo 200–299 produce ServiceException dentro del futuro, con el campo error
del cuerpo Properties cuando puede leerse y el código HTTP en el mensaje. Un cuerpo de error no interpretable
utiliza un mensaje genérico. Los fallos de transporte se normalizan como ServiceException con su causa. Los datos
de una respuesta correcta se decodifican mediante WireCodec; sus errores de formato también completan el futuro
excepcionalmente.

La construcción de una dirección o petición y la validación de argumentos locales pueden fallar de forma síncrona.
El panel atiende ambos caminos: la excepción inmediata al iniciar una acción y la finalización excepcional de un
futuro. Al presentar un error desenvuelve CompletionException para mostrar la causa útil al usuario.

Cada llamada realiza una sola petición; el adaptador no incorpora reintentos automáticos ni sondeo periódico.
ChessPanel programa consultas posteriores mediante su Timer. Antes de repetir una orden cuyo resultado sea incierto,
se debe consultar el estado y su versión, porque el backend puede haberla aplicado aunque no llegase la respuesta.

Se mantienen JDK 27, el manifiesto de BackendMain y los comandos y scripts de arranque de ambas aplicaciones.
No cambia el formato de los mensajes ni el adaptador de persistencia.

### Material de semana 10 aplicado

El material recibido de la semana 10, miércoles de teoría, propone HttpClient.sendAsync y muestra la transformación
con thenApply y el consumo con thenAccept. Esta sesión aplica esa secuencia al cliente y a los casos de uso del
frontend, conservando sus interfaces y la separación de responsabilidades.

En la versión de la sesión 10, SwingWorker mantenía receptiva la ventana mientras se utilizaba un envío HTTP
síncrono. La adaptación actual conserva el futuro a lo largo del puerto, el controlador y la presentación.
Encadenar consultas con thenCompose, normalizar errores y devolver el consumo de la vista al hilo de Swing son
soluciones de integración de este proyecto; esos elementos no se atribuyen al ZIP docente, donde no aparecen.

## Interfaz gráfica Swing

La sesión 10 incorpora BoardPanel, ChessPanel y FrontendMain, junto con SwingPresentationTest y el script opcional
scripts/frontend.ps1. El frontend se compone con ChessController y HttpChessService y se comunica con el mismo
backend HTTP que utilizan las pruebas anteriores. El dominio, los casos de uso del backend y la persistencia
mantienen sus responsabilidades.

| Tipo | Responsabilidad |
|---|---|
| BoardPanel | Dibuja el tablero recibido como FEN, las piezas, las coordenadas, la selección y el último movimiento; transforma clics en casillas. |
| ChessPanel | Presenta salas, jugadores, mensajes e histórico; conecta las acciones con ChessController y consume sus futuros en el hilo de Swing. |
| FrontendMain | Lee --server, compone controlador y adaptador HTTP, crea la ventana e inicia la actualización periódica. |

BoardPanel permite mostrar el tablero desde blancas o negras. La orientación inicial corresponde al color del
jugador, y el espectador empieza con la perspectiva de blancas. Las reglas se siguen validando en el backend.
La interfaz permite crear una sala, unirse por código o selección, copiar el código, observar una partida, mover
con clics o con los campos de origen y destino, elegir la promoción y abandonar tras confirmación.

El histórico puede recorrerse mediante su lista, el deslizador y los botones de posición anterior o siguiente.
En directo devuelve a la última posición conocida y permite volver a jugar. La reproducción es local: no modifica
el histórico ni detiene la partida de los otros jugadores.

### Búsqueda de salas

**Buscar salas** acepta parte del código de la sala o del nombre de cualquiera de los dos jugadores.
La búsqueda ignora las mayúsculas y las tildes. El selector combina esa búsqueda con **Todos los estados**,
**Esperando rival**, **En juego** o **Terminadas**. Este último incluye tanto victorias de blancas como de negras.

`RoomFilter` decide qué entradas del catálogo mostrar. La búsqueda se aplica en la ventana al catálogo
que el controlador ya ha recibido. **Actualizar salas** obtiene el catálogo del servidor y vuelve a aplicar
los criterios actuales. Si una sala seleccionada sigue visible, conserva su selección por código.
La partida abierta y el código introducido en el campo de invitación se conservan al filtrar.

### FEN visible y orientación

Con una sala abierta, **Copiar FEN** escribe en el portapapeles el valor de `ChessController.View.fen()` que
muestra el tablero. En directo corresponde a la última posición recibida. En el histórico corresponde a la
posición seleccionada, incluida la inicial. El código de invitación se copia con **Copiar código**.

**Girar tablero** invierte en esa ventana la orientación que corresponde al jugador o al espectador. La elección
se mantiene durante las actualizaciones y al pasar del histórico al directo hasta volver a pulsar el botón
o cerrar la ventana. `BoardPanel` usa la misma transformación para dibujar las piezas y traducir los clics a
casillas. La partida, el turno, los permisos y la posición histórica seleccionada se conservan al girar.

Ambos controles se aplican a la vista local. Mientras hay una consulta pendiente se deshabilitan hasta que
el panel recibe la siguiente vista. El constructor habitual utiliza el portapapeles del sistema y la prueba
puede suministrar un destino de texto para comprobar la copia sin depender del escritorio.

### Asincronía y actualización de la vista

ChessPanel inicia acciones que devuelven CompletableFuture<Void>. busy permanece activo hasta que termina el
futuro final del controlador y se consume su resultado en el hilo gráfico; no basta con haber iniciado la petición.
Mientras tanto los controles de las operaciones y del histórico permanecen deshabilitados para evitar lecturas
o acciones que compitan con la actualización pendiente.

whenCompleteAsync programa la presentación mediante SwingUtilities::invokeLater. El panel lee la nueva View,
presenta el resultado o la causa del fallo y restablece los controles desde el hilo de eventos de Swing. El estado
del controlador ya se ha actualizado antes de que esa finalización correcta pueda ser consumida por la interfaz.
Una excepción inmediata de validación se presenta en ese mismo hilo sin dejar busy activado.

Al abrir la ventana se encadenan el listado y la consulta de estado con thenCompose. Actualizar salas utiliza
el mismo encadenamiento. Un Timer intenta ejecutar refresh cada dos segundos; si hay una operación en curso o
un diálogo de promoción o abandono abierto, no inicia otra consulta. Con una sala abierta consulta esa sala;
el catálogo de otras salas se consulta con Actualizar salas. Sin sala abierta, refresh actualiza el listado.

Al cerrar la ventana se detiene el Timer. Esto no cancela necesariamente una petición HTTP ya iniciada: el futuro
puede completarse posteriormente. Las órdenes de mover o abandonar no se reenvían automáticamente; las consultas
periódicas permiten recuperar el estado cuando el servidor vuelve a estar disponible mientras la ventana siga abierta.

### Aviso de desconexión del rival

Cada consulta autenticada de un jugador registra que su cliente sigue activo en esa sala y devuelve la vista de
la sala junto con la actividad del rival. Los espectadores consultan sin credencial mediante GET. El backend indica
que el rival está desconectado cuando pasan 12 segundos sin actividad reconocida. La interfaz lo muestra en su
siguiente actualización. Si el mismo cliente vuelve a consultar, el rival vuelve a figurar como conectado.

El aviso se basa en actividad reciente. Un cliente que cambia de sala, mantiene un diálogo abierto demasiado tiempo
o pierde la red también puede aparecer desconectado. Si el servidor deja de responder, la ventana muestra el fallo
de comunicación y deja la presencia del rival sin confirmar. Tras reiniciar, el backend da hasta 12 segundos a los
clientes que conservan su sesión para volver a informar de que siguen activos.

Las marcas de tiempo viven en memoria. La consulta de presencia conserva los archivos de partidas, la versión y el
turno. La plaza queda reservada y la partida sigue disponible para observarla o reanudarla con el perfil correspondiente.
La desconexión mantiene el estado de la partida y no adjudica un resultado.

### Ejecutar las dos aplicaciones

Se necesita JDK 27, Maven y un entorno de escritorio para abrir el frontend. El backend conserva su manifiesto
BackendMain: `java -jar` sigue arrancando el servidor. El frontend utiliza su clase de entrada mediante `java -cp`.
El POM, el nivel de compilación 27 y el script de arranque del backend se mantienen.

Desde la raíz del proyecto, primero compila:

```text
mvn clean verify
```

En una terminal, inicia el backend y déjalo atendiendo peticiones:

```text
java -jar target/chess-software-1.0.0.jar --host 127.0.0.1 --port 8080 --data data
```

En otra terminal, abre un cliente:

```text
java -cp target/chess-software-1.0.0.jar software.ulpgc.chess.frontend.infrastructure.FrontendMain --server http://127.0.0.1:8080
```

Repite el comando del frontend en otra terminal para abrir el segundo jugador. Otro cliente puede utilizarse como
espectador. Todos deben apuntar al mismo servidor. `--server` tiene como valor predeterminado
`http://127.0.0.1:8080`; `--help` muestra el uso. FrontendMain informa si no hay entorno gráfico disponible.

Para recuperar la plaza tras cerrar el cliente, añade un archivo de sesión privado a cada jugador. Los archivos se
crean al entrar como jugador.

```text
java -cp target/chess-software-1.0.0.jar software.ulpgc.chess.frontend.infrastructure.FrontendMain --server http://127.0.0.1:8080 --session-file data/ana.chess-session
java -cp target/chess-software-1.0.0.jar software.ulpgc.chess.frontend.infrastructure.FrontendMain --server http://127.0.0.1:8080 --session-file data/luis.chess-session
```

Al volver a abrir un cliente con el mismo servidor y archivo, pulsa **Reanudar partida**. Cada archivo guarda
la última plaza de jugador adquirida en ese perfil y contiene su credencial. Usa uno por cliente, en una carpeta
privada. Consérvalo fuera de Git y de las capturas. Los patrones `data/` y `*.chess-session` están ignorados.
El almacenamiento del servidor conserva los hashes necesarios para validar la plaza tras un reinicio.

El script opcional ofrece el mismo arranque desde PowerShell:

```powershell
.\scripts\frontend.ps1 -Server http://127.0.0.1:8080
```

El script utiliza java desde el PATH. También puede utilizarse la ruta completa al ejecutable del JDK 27 configurado
en IntelliJ, como se indica en las instrucciones del backend.

### Uso y límites de esta etapa

1. En un cliente escribe tu nombre y pulsa Crear sala; copia su código.
2. En el otro escribe un nombre distinto, pega el código y pulsa Unirme. También puedes seleccionar una sala.
3. Espera a que aparezcan ambos jugadores y el estado activo. Las blancas empiezan.
4. Selecciona e2 y e4 o introduce ambas casillas y pulsa Mover; después juega con negras desde el otro cliente.
5. Para observar, selecciona o pega el código y pulsa Observar sin ocupar una plaza.
6. Recorre las posiciones del histórico y utiliza En directo para regresar a la posición actual.

Estos pasos describen el uso previsto; los resultados del recorrido real se consignan en el registro de la
sesión 12. Las vistas automatizadas se explican por separado en la sección de integración y evidencias.
Sin un perfil en disco, la credencial dura mientras la ventana sigue abierta. El perfil opcional permite recuperar
la última plaza con **Reanudar partida**. Al reiniciar el backend, usa el mismo directorio de partidas para que se
conserven los hashes, la sala y sus movimientos.

La interfaz desactiva las órdenes para espectadores, salas no activas y reproducción del histórico. Fuera del
turno propio se deshabilitan el movimiento, sus campos y la selección de piezas; abandonar sigue disponible si
la partida está activa y no hay otra operación en curso. Se mantienen las limitaciones del ajedrez declarado:
sin enroque, captura al paso ni adjudicación automática por mate, ahogado o tablas.

## Integración y evidencias automatizadas

La sesión 11 incorpora EndToEndTest, el flujo de GitHub Actions y tres vistas renderizadas de los componentes
Swing. EndToEndTest utiliza el backend y el repositorio de archivos reales, comunicación HTTP sobre loopback y
los mismos controladores y paneles que emplea la aplicación de escritorio.

### Recorrido de integración

El recorrido inicial compone tres ChessController con HttpChessService dentro del mismo proceso: Ana con blancas,
Luis con negras y un espectador. El servidor escucha en un puerto local disponible y FileRoomRepository utiliza
un directorio temporal de JUnit, separado del directorio de partidas utilizado al arrancar la aplicación.
Los adaptadores reciben un HttpClient compartido que se cierra al terminar el caso. Cada controlador conserva
su sesión; compartir el transporte no mezcla los tokens de los jugadores.

La prueba crea una sala, incorpora al segundo jugador y rechaza e2–e5. Una consulta posterior comprueba que la
versión no cambió y que no se añadió ningún movimiento. Después registra
cuatro movimientos válidos: e2–e4, e7–e5, g1–f3 y b8–c6. El espectador consulta la sala, selecciona la posición tras
el segundo movimiento, no puede enviar una jugada y vuelve a la posición final con live().

A continuación se cierra el servidor y se construyen otras instancias de HttpChessServer, ChessService y
FileRoomRepository sobre el mismo directorio temporal. Un nuevo controlador observador consulta la partida,
comprueba el FEN final y los cuatro movimientos y selecciona la posición inicial del histórico. Al cerrar ese
servidor, refresh comunica ServiceException y conserva la vista ya cargada.

Las llamadas del recorrido pasan por HTTP y disco reales, pero se ejecutan en una misma JVM. La recuperación
consiste en volver a cargar la partida; esta prueba no restaura una sesión de jugador ni recupera tokens después
de cerrar un cliente. Las acciones se solicitan a los controladores y no mediante clics en ventanas de escritorio.
El recorrido de escritorio se registra por separado en docs/MANUAL_VERIFICATION.md. En la adaptación asíncrona
las esperas de este test se realizan desde JUnit, con un máximo de diez segundos por operación; los controladores
y la interfaz de producción consumen los futuros mediante continuaciones.

### Vistas automatizadas de la sesión 11

Estas imágenes se obtienen renderizando ChessPanel y BoardPanel en modo headless. Los datos de las salas y las
posiciones proceden del recorrido HTTP local real descrito arriba. El panel se dibuja en una BufferedImage y se
exporta a PNG sin abrir una ventana interactiva; no son capturas de una prueba manual de botones o diálogos.

Sala creada por Ana y pendiente de un segundo jugador. Renderizado Swing headless con datos del backend HTTP local:

![Sala creada y código disponible](docs/images/01-sala.png)

Partida tras e2–e4, e7–e5, g1–f3 y b8–c6. Renderizado Swing headless con cuatro movimientos guardados mediante HTTP:

![Tablero después de cuatro movimientos](docs/images/02-tablero.png)

Espectador en la posición tras el segundo movimiento, con cuatro movimientos conservados en el histórico.
Renderizado Swing headless a partir de la sala consultada por HTTP local:

![Reproducción de la segunda posición del histórico](docs/images/03-historico.png)

Las imágenes se exportan sólo cuando se define la propiedad chess.evidence. Para regenerarlas desde la raíz del
proyecto:

```text
mvn test "-Dchess.evidence=target/evidence" "-Djava.awt.headless=true"
```

Los tres archivos se generan en target/evidence. Después de comprobar su contenido y legibilidad, se incorporan
a docs/images con sus mismos nombres. El comando habitual mvn clean verify comprueba el caso de integración,
pero no exporta imágenes si no se proporciona esa propiedad.

### Verificación en GitHub Actions

El workflow de `.github/workflows/verify.yml` está configurado en inglés para comprobar el proyecto con JDK 27
al recibir un push o una pull request. Compila y ejecuta las pruebas sobre el contenido publicado. Una ejecución
local correcta no acredita por sí sola el resultado del workflow remoto.

Después del push, debe abrirse Actions en GitHub y localizar la ejecución correspondiente al commit publicado.
Hay que comprobar su resultado y sus registros antes de afirmar que la verificación remota ha pasado. Esta
documentación no da por verificada una ejecución remota que todavía no se haya consultado.

## Verificación manual de la sesión 12

El registro del recorrido de escritorio se mantiene en [MANUAL_VERIFICATION.md](docs/MANUAL_VERIFICATION.md).
Recoge la fecha, el entorno, la versión probada, los resultados de cada paso y las incidencias. Corresponde al
código bdba63c, anterior a la sesión 13. Las pruebas automáticas y las vistas headless de la sesión 11 se documentan
por separado.

M07 registra el rechazo del backend al intentar una jugada fuera de turno en esa versión. Se conserva como evidencia
histórica; no describe el bloqueo local de controles incorporado después. El registro y sus capturas no se reescriben
para representar la versión nueva. La comprobación de la sesión 13 se realiza sobre sus archivos y su recorrido local.

El recorrido contempla dos ventanas de jugadores y una de observador, movimientos e histórico, parada del servidor
y recuperación al reiniciarlo con el mismo directorio. Los clientes se mantienen abiertos para conservar sus
credenciales locales; esto no supone recuperar sesiones después de cerrar un frontend. Los resultados concretos
se consignan en el registro, sin dar por correctos pasos que todavía no se hayan realizado.

### Capturas manuales del recorrido

Estas capturas corresponden al recorrido de bdba63c identificado en el registro, antes de la sesión 13. Se conservan
sin sustituirlas y separadas de los tres renderizados headless documentados en la sesión 11.

Vista en directo con los jugadores conectados:

![Vista manual de la partida en directo](docs/images/manual-01-live.png)

Consulta del histórico en una ventana de observador:

![Vista manual del histórico](docs/images/manual-02-history.png)

Estado de la interfaz después de recuperar la conexión con el backend:

![Vista manual tras recuperar el servidor](docs/images/manual-03-recovery.png)

## Hitos del proyecto

El hito `milestone-01-domain-contract` agrupa el modelo, FEN, las reglas de movimiento y el contrato compartido.
Es una etapa intermedia del proyecto, sin punto de entrada de la aplicación completa. La versión 1.0.0 del POM
identifica el artefacto. La etiqueta de entrega es `v1.0.0`.

El primer hito se comprobó con 52 pruebas. Los casos de uso del backend, la persistencia y la API HTTP quedan
fuera de esa etiqueta.

El segundo hito, `milestone-02-backend-and-frontend-core`, reúne el backend ejecutable con HTTP y persistencia
y los casos de uso del frontend comprobados con un doble. Se cerró con 74 pruebas y corresponde al commit
`ddb144c`. El cliente HTTP del frontend y Swing quedan fuera de esa etiqueta.

El tercer hito, `milestone-03-integrated-system`, agrupa la integración del sistema, la comunicación asíncrona
del frontend y la verificación manual registrada. No modifica las etiquetas históricas de los dos primeros hitos.

La sesión 12 separó la refactorización asíncrona y la documentación del recorrido manual en dos commits. El cierre
quedó comprobado con 85 pruebas y la etiqueta `milestone-03-integrated-system` apunta al commit `6793786`. El resultado
manual de esa etapa se consulta en su registro.

El cuarto hito, `milestone-04-desktop-improvements`, reúne los permisos de turno de la sesión 13,
la copia del FEN y el giro del tablero de la sesión 14, y el filtrado del catálogo de salas de la sesión 15.

## Compilación y pruebas

Se necesita JDK 27 y Maven.

Comando: `mvn clean verify`.

Verificaciones locales:

- Sesión 01, 18 de octubre de 2026: 11 pruebas del modelo superadas.
- Sesión 02, 20 de octubre de 2026: 32 pruebas superadas en total.
- Sesión 03, 22 de octubre de 2026: 50 pruebas superadas en total.
- Sesión 04, 28 de octubre de 2026: 52 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 05, 31 de octubre de 2026: 57 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 06, 2 de noviembre de 2026: 62 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 07, 3 de noviembre de 2026: 65 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 08, 5 de noviembre de 2026: 74 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 09, 7 de noviembre de 2026: 79 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 10, 10 de noviembre de 2026: 82 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 11, 12 de noviembre de 2026: 83 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 12, 14 de noviembre de 2026: 85 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 13, 17 de noviembre de 2026: 88 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 14, 19 de noviembre de 2026: 89 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 15, 20 de noviembre de 2026: 90 pruebas superadas en total, sin fallos, errores ni pruebas omitidas.
- Sesión 16, 24 de noviembre de 2026: 91 pruebas superadas con JDK 27 en una copia de verificación.
- Sesión 17, 26 de noviembre de 2026: 92 pruebas superadas con JDK 27 en una copia de verificación.
- Sesión 18, 28 de noviembre de 2026: 92 pruebas superadas con JDK 27 en un clon limpio de `5f4bce9`.

Distribución actual: ModelTest, 11; FenTest, 21; MoveRulesTest, 18; WireCodecTest, 2; ChessServiceTest, 5;
FileRoomRepositoryTest, 5; HttpChessServerTest, 3; ChessControllerTest, 12; HttpChessServiceTest, 6;
SwingPresentationTest, 6; EndToEndTest, 3.

El recorrido de desconexión utiliza un reloj controlado. Comprueba el aviso en Swing al expirar el tiempo del
rival, su vuelta, el rechazo de una credencial incorrecta y una consulta de espectador. Verifica que la versión,
el historial y el archivo se conservan durante la pausa y que se puede continuar cuando vuelve el jugador.
El recorrido de recuperación abre un controlador nuevo, carga el perfil y verifica que su jugador conserva el color,
la versión y la posición antes de realizar la siguiente jugada. Comprueba además el rechazo de un perfil asociado a
otro servidor y de una credencial de sala incorrecta.

Las pruebas de FEN comprueban posiciones iniciales y personalizadas, tablero vacío, campos de estado, conversión de ida
y vuelta y rechazo de formatos incorrectos. Las pruebas de movimiento comprueban aperturas, capturas, obstáculos,
protección del rey, promoción, actualización del estado y rechazo de los movimientos especiales no disponibles.
Las pruebas del contrato comprueban conversiones de sala, sesión y listado, Unicode, escapes y rechazo de campos
ausentes o cantidades fuera del límite.

Los cinco casos de ChessServiceTest comprueban el ciclo de crear, unirse, mover y abandonar; el rechazo de
espectadores, turnos incorrectos, versiones desfasadas y movimientos inválidos; los fallos de almacenamiento sin
publicar cambios; la competencia de dos jugadores por el puesto de negras; y nombres inválidos, salas inexistentes
o puestos ya ocupados. Se ejecutan con MemoryRepository, sin almacenamiento en disco, HTTP ni interfaz gráfica.

Los cinco casos de FileRoomRepositoryTest usan almacenamiento real en @TempDir. Comprueban la recuperación de
una partida al construir nuevas instancias de repositorio y servicio sobre el mismo directorio temporal, y permiten
continuar con negras utilizando el token obtenido antes de esa recuperación. También comprueban que no se guardan
tokens en claro, que un archivo corrupto detiene la carga y se conserva, que se detecta un nombre de archivo
manipulado, que un temporal sobrante no reemplaza una partida y que una ruta ocupada por un archivo se rechaza
como directorio. El reinicio se simula mediante nuevas instancias; estas pruebas no arrancan procesos, HTTP ni UI.

Los tres casos de HttpChessServerTest realizan peticiones HTTP reales sobre loopback. El primero usa un mismo
HttpClient para representar las identidades de Ana y Luis mediante tokens distintos y realizar consultas públicas
como observador. Comprueba creación, unión, movimientos, autorización, versiones, consulta y listado; después cierra
y recrea HttpChessServer y el servicio dentro de la misma JVM, conserva el directorio temporal y continúa la partida.
El segundo caso rechaza rutas, métodos, cuerpos y datos inválidos sin modificar las salas. El tercero simula un fallo
de almacenamiento mediante MemoryRepository y comprueba la respuesta 500 sin publicar la sala.

Estas pruebas no abren ventanas ni ejecutan el JAR en procesos separados. Los comandos de arranque anteriores
describen cómo utilizar la aplicación; no constituyen un registro de una prueba manual del proceso.

ChessControllerTest contiene doce casos con un servicio doble asíncrono. Comprueba sesiones, credenciales y
versiones, espectador, reproducción y sus límites, fallos del servicio, entradas inválidas y salas en espera.
Una respuesta pendiente conserva el estado anterior hasta que termina correctamente el futuro del controlador.
Los dos casos de la sesión 13 comprueban la alternancia para ambos colores y que una jugada fuera de turno no
llegue al puerto, y el abandono durante el turno rival para ambos jugadores, seguido del bloqueo de nuevas órdenes
en una partida terminada. No usa HTTP ni ventanas.

HttpChessServiceTest contiene seis casos. Cuatro utilizan un servidor HTTP de loopback con respuestas programadas
para comprobar nombres Unicode, mensajes, credenciales, versión, errores y dirección base. Otro mantiene retenida
la respuesta y comprueba que la llamada devuelve un futuro pendiente antes de liberarla. El caso integrado conecta
dos controladores al backend con FileRoomRepository, mueve con ambos colores y conserva vista y sesión local cuando
se detiene el servidor. No abre Swing ni lanza clientes en procesos independientes. Las esperas se limitan al hilo
de JUnit y tienen un límite temporal; estas pruebas no fuerzan el vencimiento de los timeouts configurados del cliente.

SwingPresentationTest contiene seis casos: correspondencia de clics y casillas en ambas orientaciones,
construcción y dibujo en memoria sin llamadas de servicio, comportamiento con un futuro pendiente y permisos
por turno, copia y giro de la vista, y filtrado de salas. Se comprueba que iniciar una consulta no espera su respuesta, que el hilo gráfico sigue respondiendo
y que los controles se habilitan en Swing después de completarla. El caso de turnos mantiene Mover, Origen y Destino
deshabilitados durante el turno rival y permite Abandonar partida; durante refresh también bloquea el abandono
y, al recibir el turno propio, habilita el movimiento en el hilo de eventos. La imagen en memoria de esta suite
no es una captura manual ni un archivo exportado. No hay una prueba automática de los diálogos modales.

El caso de copia y giro pulsa los controles en directo y en el histórico, comprueba el FEN recibido por
un destino de prueba y verifica la correspondencia de los clics tras recargar la vista y volver a directo.

El caso nuevo de catálogo combina nombre, código y estado con salas en memoria. Comprueba también que
filtrar o recargar la lista conserva una selección visible, la partida abierta y el código de invitación escrito.

El caso de EndToEndTest comprueba el recorrido integrado de sala, cuatro movimientos, espectador, posiciones
históricas, recuperación del repositorio y desconexión descrito en su sección. Además puede exportar las tres
vistas Swing si se proporciona chess.evidence. El test espera sus operaciones asíncronas desde JUnit antes de
comprobarlas; también revisa que la versión remota no cambie tras el movimiento inválido. No automatiza clics de
una sesión de escritorio ni la recuperación de credenciales de jugador tras cerrar el cliente.

## Organización de ramas

- main: hitos estables y versión evaluable de la entrega.
- develop: integración del trabajo comprobado.
- feature/01-base-model: integración del modelo.
- feature/02-fen-serialization: integración de la serialización FEN.
- feature/03-move-validation: reglas de movimiento y protección del rey.
- feature/04-shared-contract: datos compartidos y formato de intercambio.
- feature/05-backend-use-cases: casos de uso, autorización, versiones y pruebas del backend.
- feature/06-file-persistence: almacenamiento en archivos, recuperación y pruebas del repositorio.
- feature/07-http-api: API HTTP, arranque del backend y empaquetado ejecutable.
- feature/08-frontend-use-cases: puerto del frontend, controlador, sesiones locales e histórico.
- feature/09-http-client: adaptador HTTP del frontend, mensajes y errores de comunicación.
- feature/10-swing-ui: presentación Swing, arranque del cliente y trabajo en segundo plano.
- feature/11-integration-evidence: prueba integrada, vistas renderizadas y verificación en GitHub Actions.
- feature/12-manual-verification: adaptación asíncrona, recorrido manual y cierre del sistema integrado.
- feature/13-turn-controls: permisos por turno para mover y permiso independiente para abandonar.
- feature/14-fen-orientation: copia del FEN visible y giro del tablero.
- feature/15-room-filters: búsqueda local de salas por nombre, código y estado.
- feature/16-player-presence: aviso de desconexión del rival en partidas en juego.
- feature/17-resume-player-session: recuperación de la última plaza mediante un perfil local separado por jugador.
- feature/18-final-verification: evidencias actuales y verificación reproducible de la entrega.

## Límites de la entrega

- Se validan movimientos ordinarios, jaque y promoción. Enroque, captura al paso y adjudicación automática de mate,
  ahogado y tablas quedan fuera del alcance.
- El directorio de partidas se utiliza con una instancia escritora del backend. La presencia tiene un margen de
  12 segundos desde la última actividad y la desconexión deja la partida en juego.
- Cada perfil opcional permite recuperar la última plaza adquirida con ese servidor. El perfil conserva una
  credencial privada y se guarda fuera del repositorio.
