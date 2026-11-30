# RECICLASH — ¡Reciclar es ganar!

App Android nativa en **Java** que reproduce la simulación HTML original
(`docs/referencia/reciclash_mobile_app_simulation.html`).

## Requisitos
- Android Studio 2026.2 o superior (JDK incluido)
- compileSdk / targetSdk 37 · minSdk 24
- AGP 9.5.3 · Gradle 9.9.3 (wrapper incluido)

Abrir la carpeta del proyecto en Android Studio y ejecutar la configuración `app`.
Desde terminal: `gradlew assembleDebug` (APK) y `gradlew testDebugUnitTest` (pruebas).

## Arquitectura
MVVM con ViewModel + LiveData, UI en XML con ViewBinding y Navigation Component (una sola Activity).

```
com.reciclash.app
├── MainActivity            Activity única + aviso flotante (toast)
├── model/                  User, HistoryItem, RedeemedStudent, ProfessorData, ScanResult, ContainerPoint, Role
├── data/                   ReciclashRepository (estado en memoria con los datos de la simulación)
├── domain/                 BonusCalculator (regla de bonus +8 / +4 / +2 / 0, tope 100)
└── ui/
    ├── SessionViewModel    estado global compartido (usuario y canjes)
    ├── auth/               Login, Registro, Aviso de privacidad
    ├── student/            Inicio del alumno, historial, diálogo QR
    ├── scanner/            Escáner "Gemini IA" simulado
    ├── map/                Mapa de contenedores del campus
    ├── profile/            Perfil del alumno
    ├── professor/          Panel docente, lista de canjes, lector QR simulado
    └── common/             utilidades, diálogo base, fondo de puntos
```

## Alcance (igual que la simulación original)
- Todo es **simulado y en memoria**: no hay backend, base de datos, cámara ni IA reales.
  Al cerrar la app los datos vuelven a sus valores iniciales.
- Se conservan a propósito los comportamientos de la simulación, por ejemplo:
  - el bonus empieza en 64 y el contador de escaneos en 2, así que la barra no llega a 100
    y el botón de QR no aparece en uso normal;
  - el panel del profesor muestra el nombre del usuario de la sesión ("Carlos Mendoza");
  - "Simular Escaneo Exitoso" del profesor solo muestra el aviso, no agrega alumnos;
  - el usuario escrito en el login solo aparece en el mensaje de bienvenida;
  - el registro no guarda los datos capturados.
