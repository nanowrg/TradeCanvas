<div align="center">

<img src="docs/assets/tradecanvas-icon.png" alt="Icono de TradeCanvas" width="96" height="96">

<img src="docs/assets/tradecanvas-banner.svg" alt="TradeCanvas — Terminal móvil de análisis técnico" width="100%">

**Terminal móvil de análisis técnico y visualización de mercados para Android.**

Gráficos interactivos, indicadores, Pine Script v6, herramientas de dibujo y alertas en una aplicación nativa creada con Kotlin y Jetpack Compose.

[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Licencia Apache 2.0](https://img.shields.io/badge/Licencia-Apache--2.0-blue.svg)](LICENSE)

[Descargar última versión](https://github.com/nanowrg/TradeCanvas/releases/latest) · [Funcionalidades](docs/FEATURES.md) · [Reportar un problema](https://github.com/nanowrg/TradeCanvas/issues)

</div>

---

## Acerca del proyecto

TradeCanvas es una aplicación Android para consultar datos de mercado y realizar análisis técnico desde una interfaz optimizada para móviles y tabletas. Reúne gráficos configurables, indicadores, anotaciones, watchlists y alertas en un mismo espacio de trabajo.

Está desarrollada de forma nativa con **Kotlin** y **Jetpack Compose**, con persistencia local de preferencias, datos de mercado y elementos de análisis. La arquitectura prioriza el funcionamiento local-first y puede mostrar datos en caché si temporalmente no hay conexión con un proveedor.

> TradeCanvas es una herramienta de visualización y análisis. No ofrece asesoramiento financiero ni garantiza resultados. La disponibilidad y latencia dependen de cada proveedor; verifica siempre la información antes de tomar decisiones.

## Vista funcional

```mermaid
flowchart LR
    A[Proveedores de mercado] --> B[Adaptadores REST / WebSocket]
    B --> C[MarketDataRepository]
    C --> D[Room + caché de velas]
    C --> E[TerminalViewModel]
    E --> F[Jetpack Compose UI]
    F --> G[Gráfico, indicadores y dibujos]
    G --> H[Alertas y notificaciones]
    E --> I[DataStore + copia de seguridad]

    style A fill:#111827,stroke:#38bdf8,color:#f8fafc
    style B fill:#111827,stroke:#a78bfa,color:#f8fafc
    style C fill:#111827,stroke:#22c55e,color:#f8fafc
    style E fill:#111827,stroke:#facc15,color:#f8fafc
    style F fill:#111827,stroke:#ec4899,color:#f8fafc
    style G fill:#111827,stroke:#60a5fa,color:#f8fafc
```

## Funcionalidades

### Gráficos y mercados

- Lienzo interactivo con navegación táctil, zoom, desplazamiento y carga progresiva de historial.
- Velas, velas huecas, Heikin-Ashi, barras OHLC, línea, área, escalonado, baseline y formatos por cajas.
- Temporalidades de **1m, 5m, 15m, 1h, 4h y 1D**.
- Volumen, cuadrícula, cuenta regresiva, leyenda, magnetismo de cursor y escala de precio configurable.
- Modo Zen e inmersivo para reducir distracciones.
- Captura limpia del gráfico para guardar o compartir.
- Modo replay para recorrer el historial desde una vela seleccionada.

### Fuentes de datos

Integraciones para Bitget, Bitunix, Bybit, Binance, OKX, Kraken, Coinbase, KuCoin, MEXC, Gate.io, BingX, SimpleFX, OANDA, Alpaca, Twelve Data, Finnhub, Alpha Vantage e índices globales. También admite proveedores REST personalizados.

La disponibilidad de símbolos, credenciales, temporalidades y streaming depende de cada proveedor. TradeCanvas conserva las velas consultadas localmente y puede mostrar el último dato disponible si una fuente se desconecta.

### Indicadores y Pine Script

- Indicadores integrados de tendencia, volatilidad, osciladores, volumen, estructura y estrategia.
- Paneles superiores e inferiores reorganizables.
- RSI, MACD, Bollinger Bands, SuperTrend, VWAP, EMA Ribbon, Ichimoku, ATR, ADX/DMI, OBV, CMF, VPVR y herramientas SMC.
- Pine Studio para crear, editar, duplicar, validar y administrar scripts personalizados.
- Entradas configurables y personalización de visibilidad, color y grosor de trazas.
- Interprete de un subconjunto de Pine Script v6; no existe garantía de compatibilidad completa con TradingView.

### Dibujos y análisis visual

- Líneas, niveles, zonas y estructuras directamente sobre el gráfico.
- Selección, bloqueo, orden, visibilidad y edición de estilo.
- Deshacer y rehacer, plantillas favoritas y herramientas usadas recientemente.
- Dibujos asociados al símbolo y al proveedor.

### Alertas

- Alertas de precio por nivel o cruce.
- Alertas basadas en indicadores, scripts y dibujos.
- Notificaciones locales con opciones de sonido y vibración.
- Webhook HTTPS opcional y registro local de eventos.

### Sesión y datos locales

- Watchlist con símbolos favoritos.
- Preferencias visuales y de terminal persistidas con DataStore.
- Datos y entidades locales gestionados con Room.
- Exportación e importación de preferencias, watchlist, scripts, reglas y dibujos en JSON.
- Credenciales cifradas localmente mediante Android Keystore y AES-GCM.
- Interfaz disponible en español e inglés.

## Descargar e instalar

Descarga el APK publicado en [Releases](https://github.com/nanowrg/TradeCanvas/releases/latest) e instálalo en un dispositivo Android compatible. Android puede solicitar autorización para instalar aplicaciones procedentes de fuera de Play Store.

También puedes compilar el proyecto desde el código fuente.

## Requisitos de desarrollo

- Android Studio compatible con Android Gradle Plugin **9.1.1**.
- JDK **21**.
- Android SDK con **compileSdk 36.1**.
- Android **7.0 (API 24)** o posterior.

## Compilar

```bash
git clone https://github.com/nanowrg/TradeCanvas.git
cd TradeCanvas
./gradlew assembleDebug
```

En Windows usa `gradlew.bat assembleDebug`. El APK de depuración se genera en `app/build/outputs/apk/debug/`.

Para ejecutar las pruebas unitarias:

```bash
./gradlew test
```

El flujo de GitHub Actions compila el APK de lanzamiento al actualizar `main` o ejecutarlo manualmente, y publica el resultado en [Releases](https://github.com/nanowrg/TradeCanvas/releases).

## Conectar un proveedor

1. Abre la sección de conexiones de proveedor.
2. Elige un proveedor integrado o configura uno personalizado.
3. Introduce únicamente los datos exigidos por ese proveedor.
4. Selecciona Live o Demo si el proveedor lo admite.
5. Comprueba la conexión y selecciona los símbolos disponibles.

Para credenciales privadas, usa claves con permisos mínimos y de solo lectura siempre que sea posible. No habilites permisos de retiro ni compartas secretos en capturas o issues.

## Arquitectura

```text
app/src/main/java/com/example/
├── data/
│   ├── local/       # Room, DataStore, entidades y copias de seguridad
│   ├── network/     # Adaptadores de proveedores y datos de mercado
│   ├── repository/  # Alertas y acceso a datos
│   └── security/    # Cifrado local y validación de endpoints
├── engine/pine/     # Intérprete, indicadores y utilidades técnicas
├── model/           # Modelos de mercado, gráficos y temporalidades
├── ui/
│   ├── chart/       # Canvas, renderizado y herramientas de dibujo
│   ├── components/  # Terminal, paneles, watchlist y Pine Studio
│   └── theme/       # Temas y estilos
└── viewmodel/       # Estado y lógica de presentación

docs/FEATURES.md     # Resumen funcional adicional
```

## Tecnologías

- Kotlin y Jetpack Compose / Material 3
- AndroidX DataStore y Room
- Kotlin Coroutines y Flow
- OkHttp para comunicaciones HTTP
- Gradle Kotlin DSL y GitHub Actions

## Documentación y contribuciones

- [Documentación funcional](docs/FEATURES.md)
- [Issues y solicitudes de mejora](https://github.com/nanowrg/TradeCanvas/issues)

Los reportes son bienvenidos. Incluye pasos de reproducción, versión de la app y modelo/dispositivo relevante. Antes de compartir capturas o logs, elimina claves API, datos personales y credenciales.

## Licencia

TradeCanvas se distribuye bajo la licencia **Apache 2.0**. Consulta [LICENSE](LICENSE) para ver los términos completos.

## Aviso de riesgo

El contenido de TradeCanvas es exclusivamente informativo y educativo. Los mercados financieros, incluidos los criptoactivos, implican riesgo y pueden producir pérdidas. Los datos pueden retrasarse, ser incompletos o diferir entre proveedores. La aplicación no ejecuta operaciones por sí misma ni sustituye asesoramiento profesional.

---

<!-- AUTO-UPDATE:START -->
## Novedades y última compilación

| Campo | Detalle |
| --- | --- |
| **Última versión** | `v3.6.0` |
| **Última actualización** | 2026-12-28 22:29 UTC |
| **Origen de compilación** | Automática (`push` a `main`) |
| **Descargas** | [Releases de nanowrg/TradeCanvas](https://github.com/nanowrg/TradeCanvas/releases/latest) |

### Cambios recientes

- `2026-12-28` · refactor(ui): improve layout responsiveness and chart rendering (`9ca4d4d`)
- `2026-12-28` · feat(pages): compare all TradingView plans honestly, add interactive app preview, remove projections (`0b7e354`)
- `2026-12-28` · feat(pages): add TradeCanvas landing page and GitHub Pages workflow (`e6fae94`)
- `2026-12-28` · feat(update): add in-app GitHub release update manager and UI components (`4db8c4b`)
- `2026-12-28` · refactor(ui): clean up drawing toolbar container bounds and update app icons (`d5114cb`)
- `2026-12-25` · feat(chart): anchor laser pointer to chart coordinates (`e2eb964`)
- `2026-12-25` · feat(ui): add custom color palette persistence and Alpaca provider preset (`5a5e0f4`)
- `2026-12-23` · refactor: split Mew Evo into independent Mew and ORB built-in indicators (`508c0e8`)

<!-- AUTO-UPDATE:END -->
