# EcoScan

Aplicación Android nativa para una empresa que opera puntos de acopio de residuos
reciclables en Lima. Permite escanear un producto (cámara o código de barras) para
saber cómo desecharlo, registrar lo depositado y los puntos ganados, ver el historial
y el impacto ambiental acumulado, ubicar puntos de acopio en un mapa, reportar puntos
nuevos o inactivos de forma comunitaria, y recibir recordatorios y notificaciones.
Proyecto académico que se construye en 7 sprints.

## Stack

- Kotlin + Jetpack Compose (Material 3)
- Arquitectura por capas (domain / data / presentation) con MVVM — ver
  [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md)
- Hilt para inyección de dependencias
- Room para persistencia local, con migraciones versionadas
- Retrofit + OkHttp (consumo de Open Food Facts)
- CameraX + ML Kit (lectura de códigos de barras) y TensorFlow Lite (clasificación de
  residuos)
- Navigation Compose, WorkManager (recordatorios y sincronización en segundo plano) y
  DataStore (preferencias)
- Google Maps Compose + Play Services Location (mapa de puntos de acopio)
- Firebase: Auth, Firestore, Storage, Cloud Messaging, Crashlytics y Analytics
- JUnit4, MockK, Turbine, Room Testing y Compose UI Testing para pruebas
- GitHub Actions para integración continua

## Estructura de paquetes

```
app/src/main/java/pe/ecoscan/app/
├── core/
│   ├── analytics/       # CrashReporter: abstracción sobre Firebase
│   ├── common/          # DispatcherProvider, Resource, extensiones
│   ├── designsystem/    # Tema Material 3 y componentes reutilizables
│   └── network/         # Utilidades de conectividad
├── data/
│   ├── local/           # Room: entidades, DAO, converters, base de datos, migraciones
│   ├── mapper/          # Conversión entidad/DTO <-> modelo de dominio
│   ├── notification/    # FCM y canales de notificación
│   ├── preferences/     # DataStore
│   ├── reminder/        # WorkManager: recordatorios periódicos
│   ├── remote/          # Retrofit: API y DTOs
│   ├── repository/      # Implementaciones de los repositorios del dominio
│   ├── scanner/         # Extracción de huellas/clasificación a partir de la cámara
│   └── sync/            # WorkManager: sincronización con Firestore/Storage
├── di/                  # Módulos de Hilt (red, base de datos, repositorios, Firebase)
├── domain/
│   ├── model/           # Modelos puros (sin Android, Room ni Retrofit)
│   ├── notification/ preferences/ schedule/ sync/   # Lógica pura por área
│   ├── repository/      # Contratos que implementa data/
│   └── usecase/         # Casos de uso
├── presentation/
│   ├── auth/ dashboard/ history/ map/ product/ profile/ report_form/ scan/
│   │   # Pantalla + UiState + ViewModel por feature
│   └── navigation/      # Destinos, bottom bar, NavHost, EcoScanApp
├── EcoScanApplication.kt
└── MainActivity.kt
```

## Cómo ejecutarlo

1. Clona el repositorio.
2. **Firebase:** entra a la [consola de Firebase](https://console.firebase.google.com/),
   crea o abre el proyecto de EcoScan, registra la app Android con el
   `applicationId` `pe.ecoscan.app`, y descarga el archivo `google-services.json`.
   Colócalo en `app/google-services.json` (no se versiona; está en `.gitignore`).
   Si no lo agregas, el proyecto igual compila y corre, pero sin Auth/Firestore/
   Storage/Crashlytics ni el resto de servicios de Firebase.
3. **Google Maps:** en [Google Cloud Console](https://console.cloud.google.com/),
   habilita la *Maps SDK for Android* y crea una API key. Agrégala a
   `local.properties` (no se versiona) como:
   ```
   MAPS_API_KEY=tu_clave_aqui
   ```
   Sin esta clave el proyecto compila igual, pero el mapa se ve en blanco.
4. **Registra el SHA-1 de tu máquina** (lo usan tanto Firebase Auth como la
   restricción de la API key de Maps): obtén el SHA-1 de tu keystore de debug con
   ```
   ./gradlew signingReport
   ```
   y regístralo en **ambos** lugares:
   - Firebase Console → *Configuración del proyecto* → tu app Android → *Agregar
     huella digital*.
   - Google Cloud Console → *APIs y servicios* → *Credenciales* → tu API key →
     restricción de aplicaciones Android → agrega el `applicationId` y ese SHA-1.
5. Abre el proyecto en Android Studio o compílalo por línea de comandos:
   - `./gradlew assembleDebug` — genera el APK de debug.
   - `./gradlew testDebugUnitTest` — corre las pruebas unitarias (`app/src/test`).
   - Las pruebas instrumentadas (`app/src/androidTest`), incluidas las de
     migraciones de Room, requieren un emulador o dispositivo conectado:
     `./gradlew connectedAndroidTest`.

## Reglas de Firebase

`firestore.rules` y `storage.rules` viven en la raíz del repositorio como
referencia versionada, pero **no se publican automáticamente**: cada cambio debe
compararse primero con las reglas activas en la consola (ver el encabezado de cada
archivo). Para publicarlas manualmente:

- **Firestore:** consola de Firebase → *Firestore Database* → pestaña *Reglas* →
  pega el contenido de `firestore.rules` → *Publicar*.
- **Storage:** consola de Firebase → *Storage* → pestaña *Reglas* → pega el
  contenido de `storage.rules` → *Publicar*.

## Convenciones

Ver [CONTRIBUTING.md](CONTRIBUTING.md): flujo de ramas, convención de commits y
plantilla de pull request.

## Equipo e historias

| Integrante | Historias de usuario |
|---|---|
| Favinovech | HU01 (arquitectura base), HU05 (código de barras), HU09 (recordatorios y sincronización), HU10 (ecopuntos y canje de recompensas), HU13 (recomendaciones y predicción de hábitos) |
| Bryan Rodríguez T. | HU02 (autenticación), HU04 (escaneo y clasificación), HU08 (reportes comunitarios), HU11 (dashboard de impacto) |
| Francis Rodríguez Jara | HU03 (gestión de perfil), HU06 (historial), HU07 (mapa de puntos de acopio) |

## Estado del proyecto

### Completado

HU01 a HU11 y HU13: arquitectura por capas, sistema de diseño, Room con
migraciones, Retrofit, navegación Compose, autenticación con Firebase Auth,
escaneo y clasificación de residuos (CameraX + TFLite + ML Kit), gestión de
perfil, historial por usuario con sincronización, mapa de puntos de acopio,
reportes comunitarios (Firestore + Storage), recordatorios y sincronización en
segundo plano (WorkManager + FCM), un dashboard de impacto ambiental, y
gamificación con EcoPuntos: saldo con detección de escaneos duplicados por
huella perceptual, niveles e insignias desbloqueables, catálogo de
recompensas con canje y código QR, y puntos por reporte comunitario
confirmado (cobro idempotente, ver [docs/HU10.md](docs/HU10.md)). También
recomendaciones personalizadas y predicción de hábitos: meta semanal adaptada
al ritmo del usuario, predicción del material que más desecha, punto de
acopio recomendado por horario y cercanía, un motor de acciones sugeridas, y
alertas proactivas cuando el usuario reduce su frecuencia de reciclaje o deja
de reciclar (ver [docs/HU13.md](docs/HU13.md)).
