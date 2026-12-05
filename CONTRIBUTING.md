# Contribuir a EcoScan

## Flujo de ramas

- `main`: versión estable. Solo recibe merges desde `develop`.
- `develop`: rama de integración. Todo el trabajo nuevo parte de aquí.
- `feature/HUxx-nombre`: una rama por historia de usuario (o por una parte de
  ella), creada desde `develop`. Ejemplo: `feature/HU07-mapa-puntos-acopio`.

Todo pull request va dirigido a `develop`, nunca directo a `main`. Quien abre el
PR no lo fusiona: lo revisa y fusiona otra persona del equipo.

## Convención de commits

Mensajes en español, formato `tipo(alcance): descripción breve`:

- `feat`: funcionalidad nueva.
- `fix`: corrección de un defecto.
- `test`: pruebas (sin cambiar código de producción).
- `docs`: documentación.
- `chore`: tareas de mantenimiento (configuración, dependencias, `.gitignore`).
- `refactor`: cambio interno que no altera el comportamiento.
- `ci`: integración continua (workflows, scripts de build).

Ejemplos:
```
feat(map): agrega filtro por material aceptado en los puntos de acopio
test(domain): cubre WasteDisposalInfo para cada WasteCategory
chore(deps): actualiza Room a 2.7.1
```

## Pull requests

Cada PR hacia `develop` usa la plantilla de
[.github/pull_request_template.md](.github/pull_request_template.md) y debe
dejar claro qué cambia, a qué historia corresponde y cómo se probó.

Antes de abrir el PR:
- Compila: `./gradlew assembleDebug`.
- Las pruebas pasan: `./gradlew testDebugUnitTest` (y
  `./gradlew connectedAndroidTest` si tocaste algo con pruebas instrumentadas).
- No se sube `local.properties`, archivos locales de `.idea` (ver
  `.gitignore`) ni ninguna clave suelta en el código (por ejemplo, una que
  empiece con `AIza`): la `MAPS_API_KEY` siempre va en `local.properties`, en
  tu máquina.
