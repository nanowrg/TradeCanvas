<div align="center">

# TradeCanvas

**Un terminal de análisis técnico móvil, creado para explorar los mercados desde Android.**

Gráficos interactivos, indicadores, herramientas de dibujo y alertas en una aplicación nativa desarrollada con Kotlin y Jetpack Compose.

[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Licencia Apache 2.0](https://img.shields.io/badge/Licencia-Apache--2.0-blue.svg)](LICENSE)

[Descargar la última versión](https://github.com/nanowrg/TradeCanvas/releases/latest) · [Reportar un problema](https://github.com/nanowrg/TradeCanvas/issues) · [Ver funcionalidades](docs/FEATURES.md)

</div>

---

## Acerca del proyecto

TradeCanvas es una aplicación Android para consultar datos de mercado y realizar análisis técnico desde una interfaz pensada para móviles y tabletas. Reúne gráficos configurables, indicadores, anotaciones, listas de seguimiento y alertas en un mismo espacio de trabajo.

El proyecto está desarrollado de forma nativa con **Kotlin** y **Jetpack Compose**. Guarda localmente preferencias, datos de gráficos y elementos de análisis para conservar el espacio de trabajo y facilitar su uso incluso cuando la conexión no está disponible temporalmente.

> TradeCanvas es una herramienta de visualización y análisis. No ofrece asesoramiento financiero ni garantiza resultados. La disponibilidad y latencia de los datos dependen de cada proveedor. Verifica siempre la información directamente con tu proveedor antes de tomar decisiones.

## Funcionalidades

### Gráficos y mercados

- Gráficos interactivos con navegación táctil, zoom, desplazamiento y carga progresiva de historial.
- Más de un tipo de representación: velas, velas huecas, Heikin-Ashi, barras OHLC, línea, área, línea escalonada, baseline, Renko, Kagi, Line Break, Point & Figure y Range Bars, entre otros.
- Temporalidades de **1 minuto, 5 minutos, 15 minutos, 1 hora, 4 horas y 1 día**.
- Volumen, cuadrícula, cuenta regresiva de vela, leyenda, retícula con magnetismo y escalas configurables.
- Modo inmersivo y modo Zen para concentrar la pantalla en el gráfico.
- Captura del gráfico para guardar o compartir una imagen sin los controles de la aplicación.
- Reproducción del historial desde una vela seleccionada.

### Fuentes de datos

Incluye conectores para proveedores de criptomonedas, brokers, índices y APIs de datos, entre ellos **Bitget, Bitunix, Bybit, Binance, OKX, Kraken, Coinbase, KuCoin, MEXC, Gate.io, BingX, SimpleFX, OANDA, Alpaca, Twelve Data, Finnhub, Alpha Vantage** y una fuente de índices globales. También permite configurar proveedores REST personalizados.

La cobertura de símbolos, temporalidades, credenciales y actualización en vivo depende de cada proveedor. Algunos ofrecen WebSocket; otros utilizan consultas REST periódicas. TradeCanvas almacena velas localmente y puede mostrar datos en caché si la fuente no está disponible.

### Indicadores y Pine Script

- Catálogo de indicadores para tendencia, volatilidad, osciladores, volumen, estructura y estrategias.
- Indicadores en el gráfico principal o en paneles inferiores reorganizables.
- Ejemplos integrados como RSI, MACD, Bollinger Bands, SuperTrend, VWAP, EMA Ribbon, Ichimoku, ATR, ADX/DMI, OBV, CMF, perfil de volumen y herramientas de estructura de mercado.
- **Pine Studio** para crear, editar, duplicar, validar y administrar scripts e indicadores personalizados.
- Entradas configurables y personalización de visibilidad, color y grosor de las trazas.
- El intérprete implementa un subconjunto de Pine Script v6; la compatibilidad puede variar según las funciones utilizadas. No se debe asumir compatibilidad completa con TradingView.

### Dibujo y análisis visual

- Herramientas para marcar líneas, niveles, zonas y otras estructuras directamente sobre el gráfico.
- Edición, selección, bloqueo, visibilidad, orden y ajustes de estilo de los dibujos.
- Deshacer y rehacer cambios de dibujo, plantillas y herramientas favoritas o recientes.
- Notas y objetos de dibujo vinculados al símbolo y al proveedor.

### Alertas

- Alertas de precio por cruce o llegada a un nivel.
- Alertas basadas en trazas de indicadores, señales de scripts y cruces con dibujos.
- Notificaciones locales; configuración opcional de sonido y vibración.
- Envío opcional a un webhook HTTPS y registro local de eventos.

### Listas, configuración y datos locales

- Watchlist con símbolos favoritos y acceso rápido a mercados.
- Preferencias para temas, colores, velas, indicadores, herramientas de dibujo y temporalidades.
- Persistencia local de preferencias con DataStore y de datos/elementos de trabajo con Room.
- Exportación e importación de una copia de seguridad JSON de preferencias, watchlist, scripts personalizados, reglas de alerta, proveedores personalizados y dibujos.
- Las credenciales de proveedores se cifran localmente con AES-GCM y Android Keystore. **No incluyas claves privadas en capturas, informes o archivos compartidos.**
- Interfaz disponible en español e inglés.

## Capturas

![TradeCanvas en Android](public/assets/aistudio/Screenshot_20261203-020700_289a7fdd.png)

## Descargar e instalar

Descarga el APK publicado en [Releases](https://github.com/nanowrg/TradeCanvas/releases/latest) e instálalo en un dispositivo Android compatible. Android puede solicitar autorización para instalar aplicaciones descargadas fuera de Play Store.

También puedes compilar el proyecto localmente siguiendo las instrucciones de abajo.

## Requisitos para desarrollo

- Android Studio compatible con Android Gradle Plugin **9.1.1**.
- **JDK 21**.
- Android SDK con **compileSdk 36.1**.
- Android **7.0 (API 24)** o posterior para ejecutar la aplicación.

## Compilar

Clona el repositorio y ejecuta la compilación de depuración desde la raíz:

```bash
git clone https://github.com/nanowrg/TradeCanvas.git
cd TradeCanvas
./gradlew assembleDebug
```

En Windows, utiliza `gradlew.bat assembleDebug`. El APK de depuración se genera en `app/build/outputs/apk/debug/`.

Para ejecutar las pruebas unitarias:

```bash
./gradlew test
```

El flujo de GitHub Actions compila el APK de lanzamiento al actualizar `main` o al iniciarse manualmente y publica las versiones generadas en la sección [Releases](https://github.com/nanowrg/TradeCanvas/releases).

## Conectar un proveedor

1. Abre la sección de conexiones de broker/proveedor en la aplicación.
2. Elige un proveedor integrado o configura uno personalizado.
3. Completa únicamente los datos que ese proveedor solicite y selecciona el entorno disponible (por ejemplo, demo o live cuando esté soportado).
4. Comprueba la conexión y consulta los símbolos disponibles.

Los datos públicos pueden estar disponibles sin credenciales en algunos proveedores. Para credenciales privadas, utiliza claves con **permisos mínimos y de solo lectura**. No configures permisos de retiro; revisa las condiciones y límites de la API de cada proveedor antes de conectarla.

## Estructura del proyecto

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

Las contribuciones, reportes de errores y sugerencias son bienvenidos. Para reportar un problema, incluye los pasos para reproducirlo, la versión de la aplicación y la información relevante del dispositivo; elimina antes cualquier dato personal, token o clave API.

## Licencia

TradeCanvas se distribuye bajo la licencia **Apache 2.0**. Consulta el archivo [LICENSE](LICENSE) para ver los términos completos.

## Aviso de riesgo

El contenido de TradeCanvas es exclusivamente informativo y educativo. Los mercados financieros, incluidos los criptoactivos, implican riesgo y pueden producir pérdidas. Los datos pueden retrasarse, ser incompletos o diferir entre proveedores. La aplicación no es un broker, no ejecuta operaciones y no sustituye la investigación independiente ni el asesoramiento profesional.
