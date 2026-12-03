# TradeCanvas

Terminal móvil de análisis técnico y visualización de gráficos financieros para Android, desarrollada de forma nativa en **Kotlin** y **Jetpack Compose** bajo una arquitectura *local-first* sin dependencia de servidores externos.

## Características principales

- **Gráficos de velas interactivos:** Renderizado fluido con soporte para navegación táctil, zoom y lectura clara de acción del precio.
- **12 temas visuales + personalización granular:** Incluye 12 paletas predeterminadas y selectores independientes para el color de fondo del lienzo, velas alcistas y velas bajistas.
- **Panel unificado de indicadores:** Gestión centralizada para activar, configurar y combinar indicadores técnicos directamente sobre el gráfico.
- **Herramientas de dibujo y captura limpia:** Trazado de niveles y estructuras sobre el gráfico con exportación de imagen limpia que captura únicamente el lienzo, indicadores y dibujos (sin barras de interfaz).
- **Alertas y persistencia local de sesión:** Almacenamiento local mediante **Jetpack DataStore** (`PreferencesStore`) con guardado manual desde la barra superior para conservar configuración, temas y estado de trabajo.
- **Compilación automática (CI/CD):** Generación automatizada de APK firmados en modo `release` con versionado semántico (`v1.0.x`) y notas de cambios por versión mediante GitHub Actions.

## Arquitectura del proyecto

```text
app/src/main/java/com/example/
├── data/local/
│   └── PreferencesStore.kt          # Persistencia local de temas, colores y sesión (DataStore)
├── viewmodel/
│   └── TerminalViewModel.kt         # Estado reactivo del gráfico, indicadores y herramientas
└── ui/components/
    └── AlertsAndSettingsSheets.kt   # Paneles modales de alertas, ajustes y personalización
