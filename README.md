# RECICLASH — ¡Reciclar es ganar!

App Android nativa en **Java** para registrar residuos reciclados. Cada usuario tiene su cuenta,
sus escaneos (con foto) y su progreso guardados en **Supabase**.

## Requisitos
- Android Studio 2026.2 o superior (JDK incluido)
- compileSdk / targetSdk 37 · minSdk 24
- AGP 9.5.3 · Gradle 9.9.3 (wrapper incluido)
- Un proyecto de Supabase → ver **[docs/SUPABASE_SETUP.md](docs/SUPABASE_SETUP.md)**

## Puesta en marcha
1. Configura Supabase y corre la migración `supabase/migrations/001_init.sql` (guía paso a paso en `docs/SUPABASE_SETUP.md`).
2. Copia `.env.example` como `.env` y llena `SUPABASE_URL` y `SUPABASE_ANON_KEY`.
3. Abre el proyecto en Android Studio, sincroniza Gradle y ejecuta `app`.

Desde terminal: `gradlew assembleDebug` (APK) y `gradlew testDebugUnitTest` (pruebas).
Si falta el `.env`, la app arranca y muestra "Falta configurar Supabase".

## Arquitectura
MVVM con ViewModel + LiveData, UI en XML con ViewBinding y Navigation Component (una sola Activity).
Las pantallas nunca llaman a Supabase directamente: pasan por la capa de servicios.

```
com.reciclash.app
├── ReciclashApp            inicializa la conexión con Supabase
├── MainActivity            Activity única, aviso flotante y vigilancia de la sesión
├── data/
│   ├── remote/             SupabaseClient (HTTP: Auth, base de datos, Storage), SessionStore, ApiException
│   ├── service/            AuthService, ProfileService, ScanService
│   └── CampusContainers    contenido fijo del mapa del campus
├── domain/                 AuthValidator (reglas de los formularios)
├── model/                  Profile, Scan, Progress, Material, Role, ContainerPoint, RedeemedStudent
├── util/                   AppExecutors, ImageCompressor, DateFormatter
└── ui/
    ├── SessionViewModel    perfil, progreso e historial del usuario con sesión
    ├── start/              pantalla de arranque (protege las rutas)
    ├── auth/               login, registro, aviso de privacidad
    ├── student/            inicio del alumno, historial, aviso de canje
    ├── scanner/            registro de residuos con foto
    ├── map/                mapa de contenedores del campus
    ├── profile/            perfil y estadísticas por material
    ├── professor/          panel docente
    └── common/             UiState, mensajes de error, utilidades
```

## Base de datos (resumen)
| Objeto | Para qué sirve |
|---|---|
| `profiles` | Datos del usuario (se crean solos al registrarse) |
| `scans` | Cada residuo registrado, con su foto y los puntos que asignó el servidor |
| `user_progress` (vista) | Total de escaneos, puntos, nivel, puntos al siguiente nivel, bonus y escaneos por material |
| `material_points` | **Editable**: puntos por pieza de cada material |
| `levels` | **Editable**: puntos mínimos de cada nivel |
| `daily_bonus_rules`, `app_settings` | **Editable**: bonus diario (+8/+4/+2), meta del bonus y zona horaria |
| Bucket `scan-images` | Fotos privadas, una carpeta por usuario |

Row Level Security está activo en todo: cada usuario solo lee y escribe lo suyo.

## Pendiente para una fase siguiente
- Canje de puntos con QR entre alumno y profesor (tabla `redemptions` y permisos de profesor).
  Hoy el botón de QR y el panel docente informan que llegará en una próxima versión.
- Verificar el rol de profesor (hoy cualquiera puede registrarse como profesor).
