# Documentación Funcional — TradeCanvas

Desglose técnico de los 5 módulos implementados en la aplicación.

## 1. Motor de gráficos y sesión
- **Lienzo de velas (OHLC):** Visualización optimizada de series de precios con respuesta táctil para desplazamiento horizontal y ajuste de escala.
- **Barra superior reorganizada:** Acceso directo a herramientas principales y botón dedicado de **Guardar sesión**, que persiste el estado activo del gráfico y ajustes en almacenamiento local.

## 2. Sistema de temas y personalización de color
- **12 temas predeterminados:** Perfiles visuales listos para usar (modos oscuros de alto contraste, terminales clásicos y variantes personalizadas).
- **Selectores independientes:** Control individual sobre:
  - Color de fondo del gráfico.
  - Color de velas alcistas.
  - Color de velas bajistas.

## 3. Panel unificado de indicadores
- **Gestión centralizada:** Todos los indicadores técnicos se administran desde un único panel sin navegar por múltiples menús.
- **Control en tiempo real:** Activación, ajuste de parámetros y actualización inmediata sobre el lienzo principal.

## 4. Dibujo técnico y captura limpia del gráfico
- **Anotaciones sobre precio:** Herramientas de dibujo integradas para marcar zonas, líneas y estructuras directamente sobre el historial.
- **Captura limpia de pantalla:** Genera una imagen recortada que incluye **exclusivamente el gráfico, sus indicadores activos y los dibujos**, excluyendo menús, botones y barras del sistema.

## 5. Alertas, ajustes y persistencia local
- **Hojas modales (`AlertsAndSettingsSheets`):** Configuración centralizada de alertas de precio y preferencias visuales.
- **Almacenamiento sin conexión (`PreferencesStore`):** Implementado con `androidx.datastore.preferences` para garantizar lectura/escritura asíncrona segura y conservar datos entre actualizaciones de la app.
