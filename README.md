# chess-software

Sistema de salas para jugar al ajedrez entre dos usuarios. Proyecto individual de Ingeniería de Software II (ULPGC).

Un jugador crea una sala y comparte su código; otro se une con ese código y ambos juegan desde su propio cliente de
escritorio. Cualquier otro cliente puede observar la partida y recorrer su histórico. El backend valida cada
movimiento, guarda las partidas en disco y las recupera al reiniciarse.

La rama evaluable es `main`.

## Inicio rápido

Requisitos: JDK 27 y Maven 3.9. No hay dependencias externas en tiempo de ejecución; JUnit 5 solo se usa en las pruebas.

```text
mvn clean verify
java -jar target/chess-software-1.2.0.jar --port 8080 --data data
```

En otras dos terminales, un cliente por jugador:

```text
java -cp target/chess-software-1.2.0.jar software.ulpgc.chess.frontend.infrastructure.FrontendMain --server http://127.0.0.1:8080 --session-file data/ana.chess-session
java -cp target/chess-software-1.2.0.jar software.ulpgc.chess.frontend.infrastructure.FrontendMain --server http://127.0.0.1:8080 --session-file data/luis.chess-session
```

1. En el cliente de Ana escribe el nombre y pulsa **Crear sala**. Copia el código.
2. En el de Luis pega el código y pulsa **Unirme** (o selecciona la sala en la lista).
3. Mueve haciendo clic en la casilla de origen y en la de destino. Las blancas empiezan.
4. Un tercer cliente puede pulsar **Observar** y recorrer el histórico.

En Windows también existen `scripts/backend.ps1` y `scripts/frontend.ps1`.

## Arquitectura de sistemas

La documentación completa de la arquitectura, con los diagramas de sistema, la arquitectura hexagonal y el modelo UML con cardinalidades, está en [`docs/arquitectura.pdf`](docs/arquitectura.pdf).

Dos aplicaciones independientes, que se comunican solo por HTTP, y un núcleo compartido con el conocimiento del ajedrez.

```mermaid
flowchart LR
    A["Frontend Swing<br/>(Ana)"] -->|HTTP + Properties UTF-8| B
    C["Frontend Swing<br/>(Luis)"] -->|HTTP + Properties UTF-8| B
    S["Frontend Swing<br/>(espectador)"] -->|HTTP| B
    B["Backend<br/>HttpChessServer :8080"] --> D[("data/*.room<br/>un archivo por sala")]
    A -.-> P1[("ana.chess-session<br/>perfil local")]
    C -.-> P2[("luis.chess-session<br/>perfil local")]
```

| Parte | Responsabilidad | Punto de entrada |
|---|---|---|
| Backend | Salas, jugadores, turnos, validación de movimientos, persistencia y presencia | `backend.infrastructure.BackendMain` |
| Frontend | Tablero, lista de salas, histórico y envío de órdenes al backend | `frontend.infrastructure.FrontendMain` |
| `core` | Modelo del tablero, reglas de movimiento y serialización FEN, usado por ambos | (librería) |
| `contract` | Mensajes intercambiados (`RoomView`, `MoveView`, `SessionView`, `PresenceView`) y su codificación | (librería) |

El frontend nunca escribe en los archivos de partidas: todo cambio pasa por la API del backend, que es quien decide
si un movimiento es válido.

## Arquitectura hexagonal del backend

Cada aplicación separa `architecture` (lo esencial) de `infrastructure` (lo accesorio). Las dependencias apuntan
siempre hacia dentro: la infraestructura conoce la arquitectura, nunca al revés.

```mermaid
flowchart LR
    subgraph infrastructure
        HTTP["adapters.http<br/>HttpChessServer"]
        MAP["adapters.http<br/>RoomViewMapper"]
        FILE["adapters.persistence<br/>FileRoomRepository, RoomFileFormat"]
        MAIN["BackendMain<br/>BackendFactory"]
    end
    subgraph architecture
        IN["ports<br/>ChessUseCases"]
        UC["usecases<br/>ChessRooms, CreateRoom, JoinRoom,<br/>MakeMove, Resign, CheckPresence"]
        OUT["ports<br/>RoomRepository"]
        M["model<br/>Room, Player, Move, RoomStatus"]
    end
    HTTP --> IN
    UC -. implementa .-> IN
    UC --> OUT
    FILE -. implementa .-> OUT
    UC --> M
    HTTP --> MAP
    MAIN --> HTTP
    MAIN --> FILE
```

| Paquete `software.ulpgc.chess.backend…` | Clases | Papel |
|---|---|---|
| `architecture.model` | `Room`, `Player`, `Move`, `RoomStatus`, `Credentials`, `Seat`, `Presence`, `RoomPresence` | Modelo inmutable de salas y partidas |
| `architecture.model` | `TurnClaim`, `MoveOrder` | Objetos de valor de las órdenes: quién juega (sala, token, versión) y qué jugada pide. `ChessUseCases.move(TurnClaim, MoveOrder)` recibe dos objetos en lugar de seis textos sueltos |
| `architecture.ports` | `ChessUseCases` (entrada), `RoomRepository` (salida), `ChessException`, `RepositoryException` | Contratos que define la aplicación |
| `architecture.usecases` | `CreateRoom`, `JoinRoom`, `MakeMove`, `Resign`, `CheckPresence`, `ChessRooms` | Un caso de uso por clase; `ChessRooms` implementa el puerto de entrada y serializa las órdenes |
| `architecture.usecases` | `RoomRegistry`, `PlayerCredentials`, `GameAccess`, `PresenceTracker` | Colaboradores: salas en memoria, credenciales, permisos de juego y actividad |
| `infrastructure.adapters.http` | `HttpChessServer`, `RoomViewMapper` | Adaptador de entrada: un método por ruta que traduce la petición a `ChessUseCases`; `RoomViewMapper` convierte el modelo al contrato |
| `infrastructure.adapters.persistence` | `FileRoomRepository`, `RoomFileFormat` | Adaptador de salida: implementa `RoomRepository` con archivos en un formato propio, independiente del contrato HTTP |
| `infrastructure` | `BackendMain`, `BackendFactory` | Raíz de composición: único lugar donde se eligen adaptadores y se inyectan por constructor |

Los casos de uso no dependen del servidor HTTP ni del formato de archivo. Para probarlos, `ChessRoomsTest` sustituye
`FileRoomRepository` por un `MemoryRepository` en memoria sin tocar ningún caso de uso.

## Arquitectura hexagonal ligera del frontend

| Paquete `software.ulpgc.chess.frontend…` | Clases | Papel |
|---|---|---|
| `architecture.usecases` | `ChessController` | Casos de uso de interacción: crear, unirse, observar, mover, abandonar, reanudar y recorrer el histórico |
| `architecture.ports` | `ChessBackend`, `SessionStore`, `ServiceException`, `Turn`, `MoveOrder` | Puerto de servicio hacia el backend, puerto del perfil local y objetos de valor de cada jugada |
| `infrastructure.adapters.http` | `HttpChessService` | Implementa `ChessBackend` con `HttpClient.sendAsync` y `CompletableFuture` |
| `infrastructure.adapters.local` | `FileSessionStore` | Implementa `SessionStore` en un archivo `.chess-session` |
| `infrastructure.adapters.swing` | `ChessPanel`, `ChessPanelActions`, `Requests`, `MoveInput` | `ChessPanel` solo compone la ventana; `ChessPanelActions` conecta botones con `ChessController`, `Requests` gestiona las peticiones asíncronas y `MoveInput` la selección de casillas y la promoción |
| `infrastructure.adapters.swing` | `Lobby`, `RoomBrowser`, `GameArea`, `RoomDetails`, `Replay`, `HeaderBar`, `MessageBar`, `BoardPanel` | Una clase por zona de la ventana, cada una con sus propios componentes |
| `infrastructure.adapters.swing` | `ViewText`, `RoomStatusText`, `RoomFilter`, `RoomCell`, `PromotionDialog`, `Theme` | Textos de la vista, filtro y celda de la lista de salas, diálogo de promoción y estilos comunes |
| `infrastructure` | `FrontendMain`, `FrontendOptions` | Raíz de composición del cliente y lectura de sus argumentos |

Las vistas usan composición: cada clase guarda su `JPanel` y lo entrega con `component()`. Solo `BoardPanel` hereda de `JPanel`, porque Swing pide sobrescribir `paintComponent` para dibujar el tablero; las excepciones heredan de `RuntimeException` por la misma razón.

`ChessController` es observable (patrón Observer). Define su propia interfaz `ChessController.Observer` con un
método `changed(View)` y recibe los observadores por método con `add(Observer)`, que devuelve `this` para encadenar
(API fluida). Cada vez que llega una sala nueva del backend llama a `notifyObservers()`. `ChessPanel` se suscribe con
`controller.add(...)` y se redibuja al recibir el aviso. Así el caso de uso no depende de Swing: la dependencia
apunta de la vista al controlador, aunque la llamada vaya del controlador a la vista (inversión de dependencias).

La UI no construye peticiones de red. `ChessControllerTest` y `SwingPresentationTest` sustituyen `HttpChessService`
por dobles de prueba (`FakeService`, `NoNetworkService`) que implementan el mismo puerto.

## Núcleo compartido

| Paquete `software.ulpgc.chess.core…` | Clases | Papel |
|---|---|---|
| `model` | `Board`, `Square`, `File`, `Rank`, `Piece`, `Color`, `Position`, `State` | Records y enums inmutables; `Position` envuelve un `Board` y le añade el estado de la partida |
| `domain` | `MoveRules`, `GameOutcome` | Reglas de movimiento: devuelve una nueva `Position` o rechaza la jugada; `outcome` dice si la posición es jaque mate, ahogado o sigue en juego |
| `ports` | `BoardSerializer`, `BoardDeserializer`, `PositionSerializer`, `PositionDeserializer`, `StateDeserializer` | Contratos de serialización |
| `adapters` | `FenBoardSerializer`, `FenBoardDeserializer`, `FenPositionSerializer`, `FenPositionDeserializer`, `FenStateDeserializer` | Implementación FEN |

## Contrato de comunicación

Base: `http://127.0.0.1:8080`. Cuerpos y respuestas en texto `java.util.Properties` UTF-8
(`Content-Type: text/plain; charset=UTF-8`); `WireCodec` es el único que conoce ese formato. Las posiciones viajan en FEN.

| Método y ruta | Cuerpo | Respuesta |
|---|---|---|
| `GET /health` | — | 200 `status=ok` |
| `GET /rooms` | — | 200 lista de salas |
| `POST /rooms` | `player` | 201 sala + `token` + `color=White`, cabecera `Location` |
| `GET /rooms/{id}` | — | 200 sala con posición e histórico |
| `POST /rooms/{id}/join` | `player` | 200 sala + `token` + `color=Black` |
| `POST /rooms/{id}/presence` | — | 200 sala + `opponentPresence` |
| `POST /rooms/{id}/moves` | `from`, `to`, `version`, `promotion` opcional (`q`, `r`, `b`, `n`) | 200 sala actualizada |
| `POST /rooms/{id}/resign` | `version` | 200 sala terminada |

`presence`, `moves` y `resign` exigen la cabecera `X-Player-Token`. `version` debe coincidir con la de la sala:
si otro cliente cambió la partida antes, la respuesta es 409 y el cliente refresca.

| Código | Caso |
|---|---|
| 400 | Datos incompletos, campos desconocidos o movimiento inválido |
| 403 | Credencial ausente o incorrecta (por ejemplo, un espectador que intenta mover) |
| 404 | Sala o ruta inexistente |
| 405 | Método no admitido (cabecera `Allow`) |
| 409 | Turno del rival, versión desfasada, sala completa o partida no activa |
| 500 | Fallo de almacenamiento; el cambio no se publica |

Los errores llevan una clave `error` con el mensaje. Las consultas públicas nunca incluyen tokens ni hashes.

## Modelo de datos

| Concepto | Clase | Contenido |
|---|---|---|
| Usuario | `Player` | Nombre (1 a 40 caracteres); `Player.NOBODY` mientras falta el rival |
| Sala y partida | `Room` | `id` (UUID), blancas, negras, `RoomStatus`, `Position` actual, `version`, `createdAt`, movimientos y `Credentials` |
| Estado | `RoomStatus` | `WAITING`, `ACTIVE`, `WHITE_WON`, `BLACK_WON` (por jaque mate o abandono), `DRAW` (ahogado) |
| Movimiento | `Move` | Número, `Square` de origen y destino, promoción opcional, jugador, `Position` resultante e `Instant` |
| Credenciales | `Credentials` | Hash SHA-256 del token de cada jugador; el token en claro solo lo recibe su dueño |

`Room` es inmutable: `seat`, `play` y `resignedBy` devuelven una sala nueva con la versión incrementada. Así el
histórico completo queda dentro de la propia sala.

**Persistencia.** `FileRoomRepository` guarda un archivo `data/<id>.room` por sala. `RoomFileFormat` escribe ese archivo
en un formato propio (`schema=2`): datos de la sala, una entrada `move.N.*` por jugada y los dos hashes. No reutiliza
`WireCodec`, así que cambiar el contrato HTTP no afecta a las partidas guardadas, y al revés. Las partidas guardadas con la
versión 1.1.0 (`schema=1`) no se cargan: hay que vaciar `data/` antes de arrancar.

`FileRoomRepository` escribe primero un temporal y lo mueve de forma atómica, de modo que un fallo no deja
una partida a medias. Al arrancar, `RoomRegistry` carga todas las salas. Si un archivo está dañado el backend no
arranca, en lugar de perder la partida en silencio. `data/` está en `.gitignore`.

## Mecanismo para conectar usuarios

- **Código de sala**: al crear una sala se obtiene su UUID, que se copia y se pega en el otro cliente.
- **Lista de salas** con búsqueda por jugador o código y filtro por estado (esperando, en juego, terminadas).
- **Espectadores**: cualquiera puede observar una sala sin ocupar plaza.

## Idea propia

Cuatro mejoras de experiencia, todas visibles en la ventana y coherentes con el objetivo de compartir partidas:

1. **Histórico navegable y modo espectador**: se puede volver a cualquier jugada sin alterar la partida en directo.
2. **Girar el tablero y copiar el FEN** de la posición visible, para comentarla o analizarla fuera.
3. **Aviso de desconexión del rival**: si el rival deja de consultar durante 12 s, se avisa sin terminar la partida (`PresenceTracker`).
4. **Reanudar la plaza**: con `--session-file`, el cliente recuerda su credencial y vuelve a la partida tras cerrarse (`FileSessionStore`).

## Capturas

**Sala creada**, con el código listo para compartir:

![Sala creada con código disponible](docs/images/final-01-room.png)

**Tablero** con los dos jugadores tras cuatro medias jugadas:

![Tablero en directo con los dos jugadores](docs/images/final-02-board.png)

**Histórico** de una partida registrada, visto por un espectador:

![Histórico de una partida desde el modo espectador](docs/images/final-03-history.png)

## Verificación

`mvn clean verify` ejecuta 96 pruebas JUnit 5; GitHub Actions las repite en cada push (`.github/workflows/verify.yml`).

| Suite | Pruebas | Qué comprueba |
|---|---|---|
| `ModelTest`, `FenTest`, `MoveRulesTest` | 51 | Modelo inmutable, FEN de ida y vuelta, reglas, jaque, jaque mate y ahogado |
| `WireCodecTest` | 2 | Codificación del contrato |
| `RoomTest` | 2 | Transiciones inmutables de la sala y persistencia de ida y vuelta |
| `ChessRoomsTest` | 6 | Casos de uso con un repositorio en memoria: turnos, versiones, permisos, jaque mate, fallo de disco, concurrencia |
| `FileRoomRepositoryTest` | 5 | Reinicio conservando partidas, archivos dañados o renombrados |
| `HttpChessServerTest` | 3 | API real: dos clientes, espectador, errores 400/403/404/405/409/500 y reinicio |
| `ChessControllerTest`, `HttpChessServiceTest`, `SwingPresentationTest` | 24 | Frontend con dobles del puerto y contra un servidor real, y avisos a los observadores |
| `EndToEndTest` | 3 | Recorrido completo con HTTP y disco reales, desconexión y reanudación |

Comprobación manual: desde un clon limpio
se arrancó el backend, dos clientes crearon y compartieron una sala y jugaron `e2-e4`, `e7-e5`; `e2-e5` devolvió
400 sin cambiar la versión; tras reiniciar el backend con el mismo `--data`, la sala conservó posición, versión e histórico.

## Configuración

| Opción | Aplicación | Valor por defecto | Uso |
|---|---|---|---|
| `--host` | backend | `127.0.0.1` | Interfaz de escucha |
| `--port` | backend | `8080` | Puerto |
| `--data` | backend | `data` | Directorio de partidas, relativo al directorio de ejecución |
| `--server` | frontend | `http://127.0.0.1:8080` | Dirección del backend |
| `--session-file` | frontend | sin perfil | Archivo `.chess-session` para reanudar la plaza |

No hay rutas absolutas ni credenciales en el repositorio. Los perfiles y las partidas quedan fuera de Git.

## Límites conocidos

- **Reglas**: movimientos de todas las piezas, capturas, jaque (no se puede dejar el rey en jaque), promoción, jaque mate (gana quien lo da) y ahogado (tablas).
  `MakeMove` pregunta a `MoveRules.outcome` tras cada jugada y cierra la partida si procede; también se puede abandonar.
  No se implementan enroque ni captura al paso, ni tablas por repetición, por material insuficiente o por la regla de 50 movimientos.
  El enunciado no exige un motor completo, solo dejar claro qué reglas se validan.
- **Persistencia**: un único proceso backend por directorio de datos.
- **Concurrencia**: `ChessRooms` atiende las órdenes de una en una; la `version` evita que dos clientes pisen la misma jugada.
- **Comunicación**: el cliente consulta periódicamente (sondeo HTTP) en lugar de usar WebSocket. El sondeo solo trae los datos; dentro del cliente el cambio se reparte con Observer.

## Organización del repositorio

```text
src/main/java/software/ulpgc/chess/
  core/       model, domain, ports, adapters   (compartido)
  contract/   mensajes y WireCodec              (compartido)
  backend/    architecture/{model,ports,usecases}, infrastructure/{adapters,BackendMain}
  frontend/   architecture/{ports,usecases},    infrastructure/{adapters,FrontendMain}
src/test/java/...  pruebas espejo de cada parte
docs/arquitectura.pdf  arquitectura de sistema, hexagonal y UML
docs/images/       capturas del README
scripts/           arranque en PowerShell
```

Ramas: `main` (versión evaluable), `develop` (integración) y una rama `feature/NN-…` por funcionalidad, con tags
`milestone-01` a `milestone-04`, `v1.0.0`, `v1.1.0`, `v1.2.0` y `v1.3.0`.
