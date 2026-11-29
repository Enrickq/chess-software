# Verificación de la entrega

Comprobación realizada el 28 de noviembre de 2026 sobre un clon limpio de la versión `v1.1.0`, en Windows 11 con
JDK 27 y Maven 3.9.

## Compilación y pruebas

```text
mvn clean verify
```

Maven generó `target/chess-software-1.1.0.jar` y ejecutó **94 pruebas en 12 suites** sin fallos, errores ni omitidas.
`ChessRoomsTest` prueba los casos de uso con un repositorio en memoria en lugar de `FileRoomRepository`, y
`ChessControllerTest` prueba el frontend con un doble del puerto `ChessBackend` en lugar de `HttpChessService`.

## Recorrido con el JAR

Backend arrancado con `java -jar target/chess-software-1.1.0.jar --port 18080 --data data`, en un directorio que ya
contenía una sala guardada por la versión `v1.0.0`.

| Comprobación | Resultado observado |
|---|---|
| Compatibilidad | La sala guardada por `v1.0.0` se cargó con sus jugadores, su estado y sus dos movimientos |
| Crear y unirse | Ana creó la sala (201) y Luis se unió con su código; la sala pasó a `ACTIVE` |
| Movimientos | `e2-e4` y `e7-e5` aceptados (200); versión 3 |
| Movimiento inválido | `e7-e4` con negras devolvió 400 con mensaje y no cambió la versión |
| Espectador | Un movimiento sin credencial devolvió 403 |
| Reinicio | Tras parar y arrancar el backend con el mismo `--data`, la sala conservó la versión 3 y el histórico, y Ana pudo jugar `g1-f3` |
| Abandono | Luis abandonó y la sala quedó en `WHITE_WON` |
| Credenciales | El archivo `.room` contiene los hashes, nunca los tokens en claro |

## Capturas

`EndToEndTest` genera con los paneles Swing reales y un backend HTTP local las vistas de la
[sala creada](images/final-01-room.png), el [tablero con dos jugadores](images/final-02-board.png) y el
[histórico en modo espectador](images/final-03-history.png). El [registro manual anterior](MANUAL_VERIFICATION.md)
conserva las capturas de escritorio de la versión 1.0.
