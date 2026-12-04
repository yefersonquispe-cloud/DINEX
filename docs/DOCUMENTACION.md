# Documentación de Dinex

> **Tu dinero, con propósito.**

Esta guía explica el proyecto tal como está organizado en el código. Está pensada para estudiar su funcionamiento y presentarlo. La web se identifica con **dinex.tecsup20.site**. Las capturas de esta página están en `docs/capturas/`.

## 1. ¿Qué es Dinex?

Dinex es una aplicación de finanzas personales orientada a registrar ingresos, gastos y ahorro en soles. Muestra el saldo disponible, ayuda a planificar presupuestos, propone metas y presenta análisis fáciles de leer. También ofrece una alcancía física opcional llamada **Dinex YUPAY** y un asistente llamado **Dinex IA**.

El proyecto usa **Kotlin Multiplatform** para compartir la mayor parte del código y **Compose Multiplatform** para dibujar la interfaz. Tiene aplicación **Android**, aplicación **iOS** y **web** (JavaScript y WebAssembly). Algunas funciones dependen del sistema: los widgets, la burbuja fuera de la app y la lectura de notificaciones son de Android; en la web se usan archivos y almacenamiento del navegador. La app puede usarse con datos locales, mientras que la cuenta de Firebase permite sincronizar el perfil cuando hay conexión y la configuración correspondiente está disponible.

<table><tr><td><img src="capturas/01-pantalla-de-inicio-splash.jpg" alt="Presentación de Dinex" width="260"></td><td><img src="capturas/02-inicio-modo-oscuro.jpg" alt="Inicio en modo oscuro" width="260"></td><td><img src="capturas/03-inicio-modo-claro.jpg" alt="Inicio en modo claro" width="260"></td></tr></table>

Al crear una cuenta se inicia el recorrido personal de la app; la pantalla correspondiente está en `shared/src/commonMain/kotlin/com/example/dinex/ui/AuthScreens.kt`.

![Pantalla para crear cuenta](capturas/04-crear-cuenta.jpg)

## 2. Arquitectura general

### Módulos y capas

| Módulo o carpeta | Responsabilidad |
| --- | --- |
| `shared/` | Modelos, reglas financieras, repositorio, ViewModels, pantallas Compose y adaptadores por plataforma. |
| `androidApp/` | Entrada Android, manifiesto, permisos, servicio de voz, lector de notificaciones, alertas y widgets. |
| `iosApp/` | Proyecto Xcode y punto de entrada Swift que muestra la interfaz compartida. |
| `webApp/` | Punto de entrada y recursos del navegador; compila destinos JS y Wasm. |
| `functions/` | Función de Firebase que atiende las solicitudes de Dinex IA cuando se configura el proxy. |
| `docs/` | Guías, capturas y páginas de privacidad y eliminación de cuenta. |

```text
Persona
  │ toca, escribe, dicta o revisa una sugerencia
  ▼
UI Compose (shared/ui)
  ▼
DinexViewModel (estado y acciones; AssistantViewModel y MarketViewModel en sus áreas)
  ▼
DinexRepository (perfil, sesión, validación de formato y copia anterior)
  ▼
DinexStorage por plataforma ── SQLite: Android/iOS | localStorage: web
  │
  ├── DinexCloud ── HTTPS/REST ── Firebase Auth + Cloud Firestore
  ├── Dinex IA ── proxy functions/ ── Gemini (o motor local compatible)
  └── Dinex YUPAY ── HTTPS ── servidor Node-RED ── alcancía ESP32
```

**Ejemplo: registrar un movimiento.** La persona abre el formulario, elige gasto o ingreso, escribe monto y categoría y confirma. `DinexDialogs.kt` crea un `Movement`; `App.kt` entrega la acción a `DinexViewModel.saveMovement`. El ViewModel valida el monto, adjunta la ubicación a un gasto nuevo si hay permiso y dato reciente, comprueba el límite diario y llama a `persist`. El repositorio serializa el perfil y lo guarda localmente mediante `DinexStorage` (en Android, una fila de `app_state` de `dinex.db`). El `StateFlow` actualiza la pantalla y los widgets. Si existe una sesión de nube, se programa la sincronización: primero se comprueba y concilia el documento remoto cuando corresponde; luego se sube el perfil por REST a Firestore. Si no hay red, el movimiento queda local y la app vuelve a intentar sincronizar en una oportunidad posterior. Las sugerencias de notificaciones y la boleta pasan por revisión antes de entrar en este flujo.

### Guías ya existentes

Esta guía reúne el recorrido general; los detalles especializados están en [mapa del proyecto](PROJECT_MAP.md), [automatización Android](ANDROID_AUTOMATION.md), [sistema visual](DESIGN_SYSTEM.md), [importación y exportación](IMPORT_EXPORT.md), [Google Play](GOOGLE_PLAY.md), [servidor YUPAY](YUPAY_SERVIDOR.md) y [configuración de Nginx](NGINX_DINEX.md). Algunas guías describen estados anteriores; para una decisión de implementación se debe contrastar con el código actual.

## 3. Mapa detallado de archivos

Todas las rutas de estas tablas son **relativas a la raíz del repositorio** y se comprobaron en el árbol local. Los archivos generados en `build/` no son código fuente.

| Ruta | Qué hace |
| --- | --- |
| `settings.gradle.kts` | Incluye los módulos `shared`, `androidApp` y `webApp`. |
| `build.gradle.kts` | Configuración Gradle de la raíz. |
| `shared/build.gradle.kts` | Define destinos Android, iOS, JS y Wasm, dependencias y pruebas compartidas. |
| `gradle/libs.versions.toml` | Versiones y nombres de bibliotecas y complementos. |
| `gradlew` | Ejecuta el Gradle Wrapper desde la raíz. |

### Código común: presentación e interfaz

| Ruta | Qué hace |
| --- | --- |
| `shared/src/commonMain/kotlin/com/example/dinex/presentation/DinexViewModel.kt` | Mantiene el estado de sesión, movimientos, metas, presupuestos y sincronización; recibe las acciones de la UI. |
| `shared/src/commonMain/kotlin/com/example/dinex/presentation/AssistantViewModel.kt` | Estado y envío de consultas de Dinex IA. |
| `shared/src/commonMain/kotlin/com/example/dinex/presentation/MarketViewModel.kt` | Consulta y estado de las cotizaciones del mercado. |
| `shared/src/commonMain/kotlin/com/example/dinex/presentation/DinexQuickActions.kt` | Conecta acciones rápidas de widgets con la pantalla correspondiente. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/App.kt` | Raíz Compose: sesión, navegación, pantallas y diálogos. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexLaunchScreen.kt` | Presentación animada de la marca. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/AuthScreens.kt` | Crear cuenta, entrar y validaciones de formularios. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/WelcomeGuide.kt` | Guía inicial de uso. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/HomeScreen.kt` | Inicio: saldo, ahorro, actividad, presupuesto y racha. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/MovementsScreen.kt` | Historial, búsqueda, filtros y detalle de movimientos. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/PlanScreen.kt` | Presupuesto diario, límites por categoría y recordatorios. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/InsightsScreen.kt` | Análisis de gastos, categorías y gráficos. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/AssistantScreen.kt` | Conversación con Dinex IA. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/MarketScreen.kt` | Cotizaciones, gráficos y convertidor de mercado. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/TipsScreen.kt` | Consejos y salud financiera. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/YupayScreen.kt` | Pantalla de la alcancía, monedas, conexión e historial. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/YupayBrandMenu.kt` | Entrada visual y menú de Dinex YUPAY. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexDialogs.kt` | Formularios de movimiento, ahorro, meta, pasaje, boleta, recordatorio y alertas. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/TransferDialogs.kt` | Selección, revisión y guardado de importaciones y reportes. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/DeleteAccountDialog.kt` | Confirmación de eliminación de cuenta. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/LegalScreen.kt` | Términos y política dentro de la app. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/NavigationComponents.kt` | Navegación, cabeceras y perfil. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexNavigationIcons.kt` | Iconos de navegación. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexCategoryIcons.kt` | Iconos de categorías y medios de pago. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexTheme.kt` | Colores, tipografía y tema claro/oscuro. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexVisualSystem.kt` | Fondo, tarjetas y animaciones visuales compartidas. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexText.kt` | Texto adaptado a idioma y tamaño elegido. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/FadingEdges.kt` | Efectos de borde para contenido desplazable. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/GoalArtwork.kt` | Recursos visuales elegibles para metas. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/GoalIllustration.kt` | Dibujo de ilustraciones de metas. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/GuidePlatform.kt` | Contrato de acciones de la guía específicas del sistema. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/PlatformUi.kt` | Contrato de operaciones de interfaz propias de cada plataforma. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/ProfilePhoto.kt` | Selección y presentación de imagen del perfil. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/SpendingMap.kt` | Contrato visual del mapa de gastos. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/StreakBadges.kt` | Medallas y presentación de la racha de ahorro. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/PeriodCashFlow.kt` | Resumen de ingresos y egresos por periodo. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/WebWorkspace.kt` | Distribución de la interfaz para pantallas web amplias. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/WebPages.kt` | Páginas y navegación web. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/WebSummary.kt` | Resúmenes financieros para web. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/WebCharts.kt` | Gráficos de la vista web. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/WebAssistant.kt` | Presentación del asistente en la web. |

### Código común: datos, voz, integraciones y reportes

| Ruta | Qué hace |
| --- | --- |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexModels.kt` | Define movimiento, recordatorio, cuenta y otras entidades de uso común. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexRepository.kt` | Separa perfiles, migra datos antiguos, serializa formatos v2–v6 y conserva copia previa ante pérdidas sospechosas. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexStorage.kt` | Declara lectura/escritura local y utilidades de fecha compartidas. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexSerialization.kt` | Codifica movimientos, recordatorios y cuentas; interpreta importes y comandos sencillos. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexCloud.kt` | Firebase Authentication y Cloud Firestore por REST: sesión, perfiles, uso de IA y eliminación. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexCatalog.kt` | Catálogo de categorías y valores usados por las pantallas. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexBudgets.kt` | Cálculos y sugerencias de presupuesto por categoría. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexAlerts.kt` | Contrato compartido de avisos de presupuesto y ahorro. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexLocation.kt` | Punto de ubicación usado al registrar gastos. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexWidgetSnapshot.kt` | Prepara saldo, metas y presupuestos que leen los widgets. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexI18n.kt` | Selección de español, inglés y runasimi. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexAppTranslations.kt` | Traducciones de textos de la app. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DeviceAutomation.kt` | Contrato multiplataforma de voz, permisos y automatización. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/ExternalVoiceRecorder.kt` | Registra comandos de la burbuja Android en el perfil activo. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/VoiceAssistant.kt` | Interpreta frases de voz, importes, categorías, confirmaciones y consultas. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/NotificationTransactionParser.kt` | Reconoce avisos de pagos e ingresos y descarta textos no financieros. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/ReceiptScanner.kt` | Modelo y contrato de captura de boletas. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/ReceiptReading.kt` | Extrae e interpreta datos del texto de una boleta. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/TransitFare.kt` | Ciudades, tarifas y configuración del pasaje. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/FinancialTips.kt` | Calcula puntaje de salud financiera y consejos personalizados. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/MarketData.kt` | Modelos y contrato de datos de mercado. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/WebInsights.kt` | Cálculos de calendario, flujo, proyecciones y gráficos. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/GeminiAssistant.kt` | Contrato de motores de IA y estados de Gemini Nano. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexAiPrompt.kt` | Construye el contexto y las instrucciones de Dinex IA. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/DinexAiProxy.kt` | Solicitudes de IA al proxy seguro. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/WebGemini.kt` | Consulta a Gemini desde la ruta web configurada. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/GoogleIdentity.kt` | Contrato de acceso con Google. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/Yupay.kt` | Modelos, interpretación de respuestas y cliente HTTP de la alcancía. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/transfer/TransferModels.kt` | Formatos, periodos, fechas y comparación de movimientos repetidos. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/transfer/MovementImport.kt` | Lee CSV y filas Excel, reconoce columnas y prepara la vista previa. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/transfer/WorkbookCodec.kt` | Lee y escribe archivos XLSX/ZIP con límites de seguridad. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/transfer/MovementReports.kt` | Calcula totales y coordina reportes. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/transfer/WorkbookReport.kt` | Genera libros Excel. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/transfer/PdfReport.kt` | Genera el reporte PDF. |
| `shared/src/commonMain/kotlin/com/example/dinex/data/transfer/ReportAdvice.kt` | Consejos y resumen que se incorporan a reportes. |

### Código común: temas de temporada

| Ruta | Qué hace |
| --- | --- |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/Temporada.kt` | Define la selección de temporada. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/Ambiente.kt` | Elementos ambientales de los temas. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/Mascota.kt` | Mascota temática. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/SelectorTemas.kt` | Selector compartido de temas. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/Cumpleanos.kt` | Presentación de cumpleaños. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/CumpleanosFecha.kt` | Cálculo de la fecha de cumpleaños. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/AvionRegistro.kt` | Ilustración animada de registro. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/FiestasPatrias.kt` | Tema de Fiestas Patrias. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/Halloween.kt` | Tema de Halloween. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/Navidad.kt` | Tema de Navidad. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/NavidadExtras.kt` | Elementos adicionales de Navidad. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/SanValentin.kt` | Tema de San Valentín. |
| `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/Verano.kt` | Tema de verano. |

### Android y su aplicación

| Ruta | Qué hace |
| --- | --- |
| `shared/src/androidMain/kotlin/com/example/dinex/DinexStorage.android.kt` | SQLite `dinex.db`, tabla `app_state` y migración local. |
| `shared/src/androidMain/kotlin/com/example/dinex/CloudHttp.android.kt` | Peticiones HTTP de nube en Android. |
| `shared/src/androidMain/kotlin/com/example/dinex/DeviceAutomation.android.kt` | Voz, permisos y automatización nativa. |
| `shared/src/androidMain/kotlin/com/example/dinex/DinexNotificationStore.android.kt` | Bandeja local de sugerencias capturadas. |
| `shared/src/androidMain/kotlin/com/example/dinex/FileTransfer.android.kt` | Selección y guardado de archivos con el sistema. |
| `shared/src/androidMain/kotlin/com/example/dinex/GeminiAssistant.android.kt` | Selección de Gemini Nano o ruta de nube. |
| `shared/src/androidMain/kotlin/com/example/dinex/GeminiClient.android.kt` | Cliente Android para el motor Gemini. |
| `shared/src/androidMain/kotlin/com/example/dinex/GoogleIdentity.android.kt` | Entrada con Google en Android. |
| `shared/src/androidMain/kotlin/com/example/dinex/GuidePlatform.android.kt` | Acciones nativas de la guía. |
| `shared/src/androidMain/kotlin/com/example/dinex/MarketData.android.kt` | Consulta Android de cotizaciones. |
| `shared/src/androidMain/kotlin/com/example/dinex/PlatformUi.android.kt` | Puentes de interfaz Android. |
| `shared/src/androidMain/kotlin/com/example/dinex/ReceiptScanner.android.kt` | Cámara, OCR y lectura de boletas. |
| `shared/src/androidMain/kotlin/com/example/dinex/SpendingMap.android.kt` | Mapa de calor Android. |
| `shared/src/androidMain/kotlin/com/example/dinex/ui/temporada/SelectorTemas.android.kt` | Selector de temas Android. |
| `androidApp/src/main/kotlin/com/example/dinex/MainActivity.kt` | Inicia Compose y almacenamiento; atiende acciones de widget y pruebas de voz de depuración. |
| `androidApp/src/main/kotlin/com/example/dinex/DinexApp.kt` | Inicialización de la aplicación Android. |
| `androidApp/src/main/kotlin/com/example/dinex/DinexHotwordService.kt` | Servicio de micrófono «Oye Dinex» en primer plano. |
| `androidApp/src/main/kotlin/com/example/dinex/DinexVoiceCommandActivity.kt` | Pantalla de comando de voz abierta desde Android. |
| `androidApp/src/main/kotlin/com/example/dinex/DinexVoiceOverlay.kt` | Panel flotante de voz. |
| `androidApp/src/main/kotlin/com/example/dinex/DinexMascotBubbleView.kt` | Dibuja la burbuja arrastrable de la mascota. |
| `androidApp/src/main/kotlin/com/example/dinex/DinexNotificationListenerService.kt` | Captura opcional de avisos financieros de otras apps. |
| `androidApp/src/main/kotlin/com/example/dinex/DinexAlertNotifications.kt` | Avisos de presupuesto y recordatorio de ahorro con WorkManager. |
| `androidApp/src/main/kotlin/com/example/dinex/DinexBalanceWidget.kt` | Widgets de saldo, presupuesto y metas; botones de acceso rápido. |
| `androidApp/src/main/AndroidManifest.xml` | Declara actividades, servicios, receptores y permisos. |
| `androidApp/build.gradle.kts` | Configura SDK, dependencias, variantes, división por CPU y firma. |
| `androidApp/src/main/res/xml/dinex_balance_widget_info.xml` | Tamaños y configuración del widget de saldo. |
| `androidApp/src/main/res/xml/dinex_budget_widget_info.xml` | Configuración del widget de presupuesto. |
| `androidApp/src/main/res/xml/dinex_goals_widget_info.xml` | Configuración del widget de metas. |
| `androidApp/src/main/res/layout/dinex_widget_balance.xml` | Diseño principal del widget de saldo. |
| `androidApp/src/main/res/layout/dinex_widget_budget.xml` | Diseño del widget de presupuesto. |
| `androidApp/src/main/res/layout/dinex_widget_goals.xml` | Diseño del widget de metas. |
| `androidApp/src/main/res/xml/file_paths.xml` | Rutas compartibles mediante `FileProvider`. |

### iOS, web y servicios

| Ruta | Qué hace |
| --- | --- |
| `iosApp/iosApp/iOSApp.swift` | Entrada Swift de la aplicación iOS. |
| `iosApp/iosApp/ContentView.swift` | Inserta el controlador Compose en SwiftUI. |
| `iosApp/iosApp/Info.plist` | Metadatos y permisos de iOS. |
| `iosApp/iosApp/PrivacyInfo.xcprivacy` | Declaraciones de privacidad de iOS. |
| `iosApp/Configuration/Config.xcconfig` | Configuración Xcode; puede incluir un archivo privado local. |
| `iosApp/iosApp.xcodeproj/project.pbxproj` | Proyecto y ajustes de compilación Xcode. |
| `shared/src/iosMain/kotlin/com/example/dinex/MainViewController.kt` | Crea el controlador Compose que llama Swift. |
| `shared/src/iosMain/kotlin/com/example/dinex/DinexStorage.ios.kt` | Persistencia SQLite iOS. |
| `shared/src/nativeInterop/cinterop/sqlite3.def` | Puente nativo a SQLite en iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/CloudHttp.ios.kt` | HTTP de nube iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/DeviceAutomation.ios.kt` | Capacidades de dispositivo iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/FileTransfer.ios.kt` | Selector y guardado con Archivos. |
| `shared/src/iosMain/kotlin/com/example/dinex/GeminiAssistant.ios.kt` | Asistente en iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/GeminiClient.ios.kt` | Cliente Gemini iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/GoogleIdentity.ios.kt` | Entrada con Google en iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/GuidePlatform.ios.kt` | Guía iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/IosVoice.ios.kt` | Integración de voz iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/MarketData.ios.kt` | Cotizaciones en iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/PlatformUi.ios.kt` | Puentes de interfaz iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/ReceiptScanner.ios.kt` | Captura de boletas en iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/SpendingMap.ios.kt` | Mapa de gastos iOS. |
| `shared/src/iosMain/kotlin/com/example/dinex/ui/temporada/SelectorTemas.ios.kt` | Selector de temas iOS. |
| `webApp/src/webMain/kotlin/com/example/dinex/main.kt` | Inicia Compose en el navegador. |
| `webApp/build.gradle.kts` | Destinos JavaScript y Wasm del módulo web. |
| `webApp/src/webMain/resources/index.html` | Página HTML inicial. |
| `webApp/src/webMain/resources/styles.css` | Estilos de la página contenedora. |
| `webApp/src/webMain/resources/dinex-files.js` | Puente del navegador para importar y descargar archivos. |
| `webApp/src/webMain/resources/privacidad.html` | Política pública de privacidad. |
| `webApp/src/webMain/resources/eliminar-cuenta.html` | Instrucciones públicas para eliminar una cuenta. |
| `shared/src/jsMain/kotlin/com/example/dinex/DinexStorage.js.kt` | Almacenamiento `localStorage` para JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/DinexStorage.wasmJs.kt` | Almacenamiento `localStorage` para Wasm. |
| `shared/src/jsMain/kotlin/com/example/dinex/FileTransfer.js.kt` | Selección y descarga de archivos JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/FileTransfer.wasmJs.kt` | Selección y descarga de archivos Wasm. |
| `shared/src/jsMain/kotlin/com/example/dinex/CloudHttp.js.kt` | Peticiones de nube JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/CloudHttp.wasmJs.kt` | Peticiones de nube Wasm. |
| `shared/src/jsMain/kotlin/com/example/dinex/GeminiAssistant.js.kt` | Ruta de asistente JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/GeminiAssistant.wasmJs.kt` | Ruta de asistente Wasm. |
| `shared/src/jsMain/kotlin/com/example/dinex/MarketData.js.kt` | Cotizaciones JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/MarketData.wasmJs.kt` | Cotizaciones Wasm. |
| `shared/src/jsMain/kotlin/com/example/dinex/DeviceAutomation.js.kt` | Funciones de dispositivo disponibles en JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/DeviceAutomation.wasmJs.kt` | Funciones de dispositivo disponibles en Wasm. |
| `shared/src/jsMain/kotlin/com/example/dinex/GoogleIdentity.js.kt` | Acceso con Google en JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/GoogleIdentity.wasmJs.kt` | Acceso con Google en Wasm. |
| `shared/src/jsMain/kotlin/com/example/dinex/GuidePlatform.js.kt` | Guía JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/GuidePlatform.wasmJs.kt` | Guía Wasm. |
| `shared/src/jsMain/kotlin/com/example/dinex/PlatformUi.js.kt` | Puentes de interfaz JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/PlatformUi.wasmJs.kt` | Puentes de interfaz Wasm. |
| `shared/src/jsMain/kotlin/com/example/dinex/ReceiptScanner.js.kt` | Captura de boletas JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/ReceiptScanner.wasmJs.kt` | Captura de boletas Wasm. |
| `shared/src/jsMain/kotlin/com/example/dinex/SpendingMap.js.kt` | Mapa de gastos JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/SpendingMap.wasmJs.kt` | Mapa de gastos Wasm. |
| `shared/src/jsMain/kotlin/com/example/dinex/ui/temporada/SelectorTemas.js.kt` | Selector de temas JS. |
| `shared/src/wasmJsMain/kotlin/com/example/dinex/ui/temporada/SelectorTemas.wasmJs.kt` | Selector de temas Wasm. |
| `firebase.json` | Configuración de los recursos Firebase del repositorio. |
| `firestore.rules` | Reglas de acceso a perfiles y reportes. |
| `functions/index.js` | Función HTTP de Dinex IA: verifica sesión, aplica cupos y consulta Gemini. |
| `functions/package.json` | Dependencias y versión de Node para la función. |

El servidor **Node-RED y el programa del ESP32** de YUPAY no aparecen como carpetas de código en este repositorio; su integración se describe en [YUPAY_SERVIDOR.md](YUPAY_SERVIDOR.md). Las otras implementaciones por plataforma siguen el mismo patrón `Nombre.android.kt`, `.ios.kt`, `.js.kt` y `.wasmJs.kt`.

### Pruebas

| Ruta | Qué comprueba |
| --- | --- |
| `shared/src/commonTest/kotlin/com/example/dinex/CloudSyncTest.kt` | Conciliación y protección de datos en nube. |
| `shared/src/commonTest/kotlin/com/example/dinex/DinexViewModelTest.kt` | Acciones financieras, perfiles y estado de la aplicación. |
| `shared/src/commonTest/kotlin/com/example/dinex/PresentationViewModelTest.kt` | Estados de presentación. |
| `shared/src/commonTest/kotlin/com/example/dinex/MovementTransferTest.kt` | Importación, fechas, duplicados y exportación. |
| `shared/src/commonTest/kotlin/com/example/dinex/VoiceAssistantTest.kt` | Interpretación de comandos de voz. |
| `shared/src/commonTest/kotlin/com/example/dinex/VoiceAmountCategoryTest.kt` | Montos y categorías dictados. |
| `shared/src/commonTest/kotlin/com/example/dinex/VoiceIncomeTest.kt` | Ingresos dictados. |
| `shared/src/commonTest/kotlin/com/example/dinex/NotificationIncomeTest.kt` | Avisos de ingresos y gastos. |
| `shared/src/commonTest/kotlin/com/example/dinex/ReceiptReadingTest.kt` | Lectura de boletas. |
| `shared/src/commonTest/kotlin/com/example/dinex/TransitFareTest.kt` | Tarifas de pasaje. |
| `shared/src/commonTest/kotlin/com/example/dinex/YupayTest.kt` | Datos y operaciones de YUPAY. |
| `shared/src/commonTest/kotlin/com/example/dinex/DinexAlertsTest.kt` | Reglas de alertas. |
| `shared/src/commonTest/kotlin/com/example/dinex/DinexAiPromptTest.kt` | Preparación de consultas de IA. |
| `shared/src/commonTest/kotlin/com/example/dinex/MarketDataTest.kt` | Datos de mercado. |
| `shared/src/commonTest/kotlin/com/example/dinex/FinancialTipsTest.kt` | Consejos y puntaje. |
| `shared/src/commonTest/kotlin/com/example/dinex/ReportAdviceTest.kt` | Consejos del reporte. |
| `shared/src/commonTest/kotlin/com/example/dinex/SpendingMapTest.kt` | Agrupación de ubicaciones. |
| `shared/src/commonTest/kotlin/com/example/dinex/WebInsightsTest.kt` | Cálculos para gráficos web. |
| `shared/src/commonTest/kotlin/com/example/dinex/WidgetSnapshotTest.kt` | Contenido de widgets. |
| `shared/src/commonTest/kotlin/com/example/dinex/TranslationsTest.kt` | Textos traducidos. |
| `shared/src/commonTest/kotlin/com/example/dinex/DinexDesignTest.kt` | Reglas del sistema visual. |
| `shared/src/commonTest/kotlin/com/example/dinex/TemporadaTest.kt` | Temas de temporada. |
| `shared/src/commonTest/kotlin/com/example/dinex/SharedCommonTest.kt` | Lógica común básica. |
| `shared/src/androidHostTest/kotlin/com/example/dinex/SharedLogicAndroidHostTest.kt` | Integración de lógica compartida en Android host. |
| `shared/src/androidHostTest/kotlin/com/example/dinex/WorkbookInteropTest.kt` | Compatibilidad de libros y reportes. |
| `shared/src/androidHostTest/kotlin/com/example/dinex/FirebaseEmulatorDeletionTest.kt` | Eliminación de cuenta contra emulador Firebase. |
| `shared/src/iosTest/kotlin/com/example/dinex/SharedLogicIOSTest.kt` | Lógica compartida en iOS. |
| `shared/src/iosTest/kotlin/com/example/dinex/SqliteIOSTest.kt` | Persistencia SQLite iOS. |

## 4. Funciones de la app

Las imágenes muestran pantallas reales del proyecto. Una función sin captura propia usa una pantalla relacionada; en esos casos la imagen sirve de contexto, no de prueba de un permiso o servicio externo.

### Inicio

Muestra el saldo disponible, el ahorro, la actividad reciente, el avance del presupuesto diario y la racha. Desde allí se llega al registro rápido. Lo implementan `shared/src/commonMain/kotlin/com/example/dinex/ui/HomeScreen.kt`, `shared/src/commonMain/kotlin/com/example/dinex/ui/App.kt` y `shared/src/commonMain/kotlin/com/example/dinex/presentation/DinexViewModel.kt`.

<table><tr><td><img src="capturas/02-inicio-modo-oscuro.jpg" alt="Inicio oscuro" width="260"></td><td><img src="capturas/03-inicio-modo-claro.jpg" alt="Inicio claro" width="260"></td><td><img src="capturas/01-inicio.jpg" alt="Vista anterior de Inicio" width="260"></td></tr></table>

### Movimientos: búsqueda y filtros

Presenta el historial y permite buscar por nombre, categoría o medio de pago. Los filtros distinguen todos, gastos e ingresos, además de categoría, medio y día. También permite abrir la importación y la exportación. Lo implementan `shared/src/commonMain/kotlin/com/example/dinex/ui/MovementsScreen.kt` y `shared/src/commonMain/kotlin/com/example/dinex/ui/TransferDialogs.kt`.

<table><tr><td><img src="capturas/12-movimientos-filtros-sin-resultados.jpg" alt="Filtros de movimientos" width="260"></td><td><img src="capturas/02-movimientos.jpg" alt="Vista anterior de Movimientos" width="260"></td></tr></table>

### Registrar gasto, ingreso y ahorro

El botón de registro abre formularios para gasto o ingreso: monto, concepto, categoría, fecha y medio. Al guardar un gasto se revisa el límite diario; si lo supera, se avisa antes de confirmar. El ahorro se asigna a una meta y reduce el saldo disponible, sin presentarse como un gasto ordinario. Los archivos principales son `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexDialogs.kt`, `shared/src/commonMain/kotlin/com/example/dinex/presentation/DinexViewModel.kt` y `shared/src/commonMain/kotlin/com/example/dinex/data/DinexModels.kt`.

<table><tr><td><img src="capturas/10-nuevo-gasto.jpg" alt="Nuevo gasto" width="260"></td><td><img src="capturas/11-nuevo-ingreso-mas-detalles.jpg" alt="Nuevo ingreso" width="260"></td><td><img src="capturas/31-agregar-ahorro.jpg" alt="Agregar ahorro" width="260"></td></tr></table>

### Escanear boleta

Permite fotografiar o seleccionar un comprobante, leer su texto y proponer un gasto. La persona revisa el resultado antes de guardarlo; una lectura automática puede equivocarse. En Android intervienen cámara y OCR de ML Kit. Implementación: `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexDialogs.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/ReceiptReading.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/ReceiptScanner.kt` y `shared/src/androidMain/kotlin/com/example/dinex/ReceiptScanner.android.kt`. La captura siguiente muestra el formulario donde termina la revisión; no hay una captura específica del escáner en `docs/capturas/`.

![Formulario de gasto usado al revisar un registro](capturas/10-nuevo-gasto.jpg)

### Oye Dinex: voz y burbuja

En Android, con permiso de micrófono y activación voluntaria, «Oye Dinex» escucha comandos de registro y consultas. La burbuja puede verse sobre otras aplicaciones si se concede ese permiso; el servicio muestra una notificación permanente y se pausa tras inactividad. En iOS y web no se ofrece una burbuja sobre otras apps. Implementación: `androidApp/src/main/kotlin/com/example/dinex/DinexHotwordService.kt`, `androidApp/src/main/kotlin/com/example/dinex/DinexVoiceOverlay.kt`, `androidApp/src/main/kotlin/com/example/dinex/DinexMascotBubbleView.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/VoiceAssistant.kt` y `shared/src/commonMain/kotlin/com/example/dinex/data/ExternalVoiceRecorder.kt`. Pasos de permisos: [ANDROID_AUTOMATION.md](ANDROID_AUTOMATION.md).

<table><tr><td><img src="capturas/23-oye-dinex-burbuja-fuera-de-la-app.jpg" alt="Burbuja fuera de Dinex" width="260"></td><td><img src="capturas/24-oye-dinex-respuesta.jpg" alt="Respuesta de voz" width="260"></td></tr></table>

### Pasaje por ciudad

Permite elegir ciudad y tarifa completa o media. Una acción rápida registra el costo del pasaje como gasto y ofrece deshacerlo. La configuración se conserva en el perfil. Implementación: `shared/src/commonMain/kotlin/com/example/dinex/data/TransitFare.kt`, `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexDialogs.kt` y `shared/src/commonMain/kotlin/com/example/dinex/presentation/DinexViewModel.kt`.

<table><tr><td><img src="capturas/20-pasaje-elegir-ciudad.jpg" alt="Elegir ciudad" width="260"></td><td><img src="capturas/21-pasaje-tarifas.jpg" alt="Tarifas de pasaje" width="260"></td><td><img src="capturas/22-pasaje-registrado-deshacer.jpg" alt="Pasaje registrado" width="260"></td></tr></table>

### Metas de ahorro y racha

Se pueden crear varias metas con un objetivo y agregarles ahorro. La racha cuenta días consecutivos con ahorro; varios depósitos el mismo día no la aumentan varias veces. Hay medallas y una celebración al alcanzar una meta. Implementación: `shared/src/commonMain/kotlin/com/example/dinex/presentation/DinexViewModel.kt`, `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexDialogs.kt`, `shared/src/commonMain/kotlin/com/example/dinex/ui/StreakBadges.kt` y `shared/src/commonMain/kotlin/com/example/dinex/data/DinexRepository.kt`.

<table><tr><td><img src="capturas/30-meta-de-ahorro.jpg" alt="Meta de ahorro" width="260"></td><td><img src="capturas/31-agregar-ahorro.jpg" alt="Aportar a una meta" width="260"></td><td><img src="capturas/05-metas.jpg" alt="Vista anterior de metas" width="260"></td></tr></table>

### Plan, presupuestos y recordatorios

El plan muestra el presupuesto diario y límites mensuales por categoría. La app sugiere cifras según los ingresos y el historial; también se pueden ajustar manualmente o volver a las sugerencias. Los recordatorios anotan pagos pendientes y, al marcar uno como realizado, pueden registrar el gasto. Implementación: `shared/src/commonMain/kotlin/com/example/dinex/ui/PlanScreen.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/DinexBudgets.kt`, `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexDialogs.kt` y `shared/src/commonMain/kotlin/com/example/dinex/presentation/DinexViewModel.kt`.

<table><tr><td><img src="capturas/40-plan-ajustar-presupuestos.jpg" alt="Ajustar presupuestos" width="260"></td><td><img src="capturas/41-plan-aviso-supera-ingresos.jpg" alt="Aviso de presupuesto" width="260"></td><td><img src="capturas/03-plan.jpg" alt="Vista anterior de Plan" width="260"></td></tr></table>
<table><tr><td><img src="capturas/42-nuevo-recordatorio.jpg" alt="Nuevo recordatorio" width="260"></td><td><img src="capturas/43-pago-realizado.jpg" alt="Pago realizado" width="260"></td></tr></table>

### Análisis

Resume ingresos y egresos, distribución por categoría y gastos pequeños frecuentes («gastos hormiga»). Se puede escoger el mes. En Android, con permiso de ubicación, también hay mapa de calor de gastos; el mapa necesita red para mostrar calles. Implementación: `shared/src/commonMain/kotlin/com/example/dinex/ui/InsightsScreen.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/WebInsights.kt`, `shared/src/commonMain/kotlin/com/example/dinex/ui/SpendingMap.kt` y `shared/src/androidMain/kotlin/com/example/dinex/SpendingMap.android.kt`.

<table><tr><td><img src="capturas/50-analisis-elegir-mes.jpg" alt="Elegir mes" width="260"></td><td><img src="capturas/51-analisis-categorias-y-hormiga.jpg" alt="Categorías y gastos hormiga" width="260"></td><td><img src="capturas/04-analisis.jpg" alt="Vista anterior de Análisis" width="260"></td></tr></table>

### Dinex IA

Responde preguntas sobre las finanzas de la persona. En Android intenta Gemini Nano local cuando el equipo lo admite; para la nube usa la ruta configurada, preferentemente el proxy de `functions/` que verifica la sesión y aplica límites. En la web puede ofrecer respuestas locales si no hay una ruta remota configurada. La disponibilidad depende del equipo, la conexión y la configuración del proyecto. Implementación: `shared/src/commonMain/kotlin/com/example/dinex/ui/AssistantScreen.kt`, `shared/src/commonMain/kotlin/com/example/dinex/presentation/AssistantViewModel.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/DinexAiPrompt.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/DinexAiProxy.kt`, `shared/src/androidMain/kotlin/com/example/dinex/GeminiAssistant.android.kt` y `functions/index.js`.

![Pantalla de Dinex IA](capturas/06-ia.jpg)

### Mercado en vivo

Muestra cotizaciones de divisas, metales y criptomonedas, con gráfico y convertidor. Los valores proceden de servicios externos y requieren conexión; no son un saldo de la cuenta. Implementación: `shared/src/commonMain/kotlin/com/example/dinex/ui/MarketScreen.kt`, `shared/src/commonMain/kotlin/com/example/dinex/presentation/MarketViewModel.kt` y `shared/src/commonMain/kotlin/com/example/dinex/data/MarketData.kt`.

<table><tr><td><img src="capturas/60-mercado-cripto-grafico.jpg" alt="Gráfico de criptomoneda" width="260"></td><td><img src="capturas/07-mercado.jpg" alt="Vista anterior de Mercado" width="260"></td></tr></table>

### Consejos

Presenta sugerencias relacionadas con los movimientos, metas y hábitos, además de un puntaje de salud financiera y piezas educativas breves. Los cálculos de esta sección se realizan a partir del perfil. Implementación: `shared/src/commonMain/kotlin/com/example/dinex/ui/TipsScreen.kt` y `shared/src/commonMain/kotlin/com/example/dinex/data/FinancialTips.kt`.

<table><tr><td><img src="capturas/61-consejos-para-ti.jpg" alt="Consejos para ti" width="260"></td><td><img src="capturas/62-consejos-aprende-en-1-minuto.jpg" alt="Aprende en un minuto" width="260"></td><td><img src="capturas/08-consejos.jpg" alt="Vista anterior de Consejos" width="260"></td></tr></table>

### Importar y exportar Excel, CSV y PDF

En **Movimientos** se puede importar `.xlsx`, `.csv`, `.tsv` o texto CSV: antes de guardar se muestra una vista previa con filas válidas, rechazadas y advertencias. La opción de omitir repetidos compara datos del movimiento. La exportación crea reportes `.xlsx`, CSV o PDF para un periodo elegido. El reporte contiene movimientos; no reemplaza una copia completa de metas y preferencias. Implementación: `shared/src/commonMain/kotlin/com/example/dinex/ui/TransferDialogs.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/transfer/MovementImport.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/transfer/MovementReports.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/transfer/WorkbookReport.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/transfer/PdfReport.kt` y los `FileTransfer` de cada plataforma. Límites y formatos: [IMPORT_EXPORT.md](IMPORT_EXPORT.md).

<table><tr><td><img src="capturas/13-importar-csv-vista-previa.jpg" alt="Vista previa CSV" width="260"></td><td><img src="capturas/14-exportar-reporte.jpg" alt="Exportar reporte" width="260"></td></tr></table>

### Widgets

Android ofrece widgets de saldo, presupuesto y metas. Reflejan una instantánea del perfil y tienen accesos a acciones de la app; existe una opción para ocultar cifras. Implementación: `androidApp/src/main/kotlin/com/example/dinex/DinexBalanceWidget.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/DinexWidgetSnapshot.kt`, las vistas `androidApp/src/main/res/layout/dinex_widget_balance.xml`, `androidApp/src/main/res/layout/dinex_widget_budget.xml` y `androidApp/src/main/res/layout/dinex_widget_goals.xml`. La imagen contextual muestra los datos de Inicio que alimentan el widget; no es una captura del escritorio Android.

![Datos de Inicio usados por los widgets](capturas/01-inicio.jpg)

### Registro automático por notificaciones de Yape y Plin

En Android, si la persona activa el acceso a notificaciones, el servicio interpreta avisos visibles de pagos y cobros. Descarta promociones y avisos no concluyentes; las propuestas se revisan antes de importar. No ejecuta transferencias ni lee notificaciones en iOS o web. Implementación: `androidApp/src/main/kotlin/com/example/dinex/DinexNotificationListenerService.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/NotificationTransactionParser.kt`, `shared/src/androidMain/kotlin/com/example/dinex/DinexNotificationStore.android.kt` y `shared/src/commonMain/kotlin/com/example/dinex/presentation/DinexViewModel.kt`. Guía de activación: [ANDROID_AUTOMATION.md](ANDROID_AUTOMATION.md). La imagen contextual muestra el historial donde se revisan los movimientos.

![Movimientos, destino de las sugerencias confirmadas](capturas/02-movimientos.jpg)

### Dinex YUPAY

Es una alcancía física con ESP32. La pantalla consulta al servidor Node-RED para mostrar total, monedas e historial, y puede asociar lo contado por la alcancía a una meta. Las monedas físicas no se suman como ingreso normal ni se mezclan con el saldo disponible. Requiere dispositivo y servidor operativos, conexión y cuenta autorizada. Implementación: `shared/src/commonMain/kotlin/com/example/dinex/ui/YupayScreen.kt`, `shared/src/commonMain/kotlin/com/example/dinex/ui/YupayBrandMenu.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/Yupay.kt` y `shared/src/commonMain/kotlin/com/example/dinex/presentation/DinexViewModel.kt`. Ver [YUPAY_SERVIDOR.md](YUPAY_SERVIDOR.md) y [NGINX_DINEX.md](NGINX_DINEX.md).

<table><tr><td><img src="capturas/80-yupay-alcancia.jpg" alt="Alcancía YUPAY" width="260"></td><td><img src="capturas/81-yupay-historial.jpg" alt="Historial YUPAY" width="260"></td></tr></table>

### Perfil, preferencias, idiomas y temas

El perfil reúne ajustes de apariencia clara u oscura, tamaño del texto, reducción de movimiento, alertas, recordatorios y privacidad de widgets. Permite elegir **español (`es`)**, **inglés (`en`)** y **runasimi (`qu`)**; un texto sin traducción aparece en español. También hay temas de temporada y opciones de cuenta. Implementación: `shared/src/commonMain/kotlin/com/example/dinex/ui/NavigationComponents.kt`, `shared/src/commonMain/kotlin/com/example/dinex/ui/DinexTheme.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/DinexI18n.kt`, `shared/src/commonMain/kotlin/com/example/dinex/data/DinexAppTranslations.kt`, `shared/src/commonMain/kotlin/com/example/dinex/ui/temporada/SelectorTemas.kt` y `shared/src/commonMain/kotlin/com/example/dinex/data/DinexRepository.kt`. Ver [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md).

<table><tr><td><img src="capturas/70-perfil.jpg" alt="Perfil" width="260"></td><td><img src="capturas/71-perfil-preferencias.jpg" alt="Preferencias" width="260"></td><td><img src="capturas/72-perfil-recordatorios.jpg" alt="Recordatorios del perfil" width="260"></td></tr></table>

![Vista anterior de Perfil](capturas/09-perfil.jpg)

## 5. Datos y seguridad

- **Guardado local.** Android usa `dinex.db`, una base SQLite con tabla `app_state`; iOS también usa SQLite; JS y Wasm usan `localStorage` del navegador. Un perfil se guarda como un valor completo, junto a otras claves de sesión y preferencias. `DinexRepository` migra datos anteriores cuando corresponde.
- **Formato del perfil.** `packProfile` escribe campos con su longitud para evitar ambigüedad. `unpackProfileOrNull` reconoce versiones **v2, v3, v4, v5 y v6** y rechaza estructuras dañadas. Actualmente se escribe **v5** si no hay pasaje configurado y **v6** si lo hay. Eso permite que versiones anteriores lean perfiles sin el campo nuevo.
- **Sincronización.** `DinexCloud` usa Firebase Authentication y Firestore por HTTPS/REST. `DinexViewModel.reconcile` compara el perfil local y remoto, puede combinar movimientos que solo existen en un lado y conserva ilustraciones locales de metas al bajar datos. `cloudChecked` indica que ya se revisó la nube en la sesión; `uploadsBlocked` impide subir cuando hay datos ilegibles. El envío se retrasa brevemente para agrupar cambios; si no hay conexión, se conserva el guardado local.
- **Protección ante pérdida.** Antes de reemplazar un perfil, el repositorio guarda una copia `profile_backup:` cuando el perfil anterior es ilegible o desaparecen muchos movimientos. También impide editar si el perfil local no se puede leer. En sincronización se usa la condición de existencia del documento remoto para evitar recrearlo sin comprobar la cuenta. Estas medidas reducen riesgos, pero no sustituyen una copia externa verificada.
- **Actualizaciones Android.** `androidApp/build.gradle.kts` asigna la misma configuración de firma a `debug` y `release` **solo si** existe la clave de subida privada configurada localmente. Para instalar encima con `adb install -r`, el APK nuevo debe tener la **misma firma y el mismo identificador de paquete** que el instalado. Si no coincide, Android no permite actualizarlo; desinstalar primero borraría los datos locales. El manifiesto actual declara **`android:allowBackup="false"`**: el respaldo automático de Android está desactivado. No se debe presentar como protección activa de actualización.
- **Credenciales y permisos.** No se guarda la contraseña de Firebase: se conserva información de sesión y un token de renovación. La ruta local heredada usa un resumen de credencial, no texto plano. Los datos financieros de nube se limitan por reglas de Firestore; la función de IA comprueba la sesión. Micrófono, cámara, ubicación, notificaciones y superposición dependen de permisos concedidos por la persona.
- **Archivos privados.** Existen configuraciones locales llamadas `androidApp/google-services.json`, `keystore.properties`, `local.properties` e `iosApp/Configuration/Secrets.xcconfig`; son privadas y no deben publicarse ni copiarse en la documentación. La ruta de IA recomendada usa el proxy para que la credencial del proveedor permanezca en el servidor.

## 6. Cómo compilar, instalar y probar

Ejecutar desde la raíz del proyecto con JDK y Android SDK instalados. Para iOS hace falta macOS con Xcode. El archivo `local.properties` es una configuración privada del equipo. Los servicios remotos requieren su propia configuración; los comandos siguientes no los despliegan.

```sh
# Pruebas de lógica compartida y APK de depuración
./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug

# Web: ejecutar en desarrollo y generar distribución JavaScript
./gradlew :webApp:jsBrowserDevelopmentRun
./gradlew :webApp:jsBrowserDistribution

# Compilar el framework para simulador iOS
DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer ./gradlew :shared:compileKotlinIosSimulatorArm64
```

Para abrir iOS como aplicación, usar `iosApp/iosApp.xcodeproj` en Xcode. Para la web publicada, [NGINX_DINEX.md](NGINX_DINEX.md) explica el destino de la distribución y el proxy de `/alcancia/`.

El APK de depuración se divide por arquitectura de CPU. En el árbol actual se verificaron `androidApp/build/outputs/apk/debug/androidApp-arm64-v8a-debug.apk` y `androidApp/build/outputs/apk/debug/androidApp-armeabi-v7a-debug.apk`. Elegir el que corresponda al dispositivo:

```sh
adb devices
adb install -r androidApp/build/outputs/apk/debug/androidApp-arm64-v8a-debug.apk
```

Si Android rechaza la actualización por firma distinta, no desinstalar para «arreglarlo» sin respaldar los datos: comprobar la firma y la variante que se instaló. Para verificar UI y voz en una compilación **debug**, `MainActivity` ofrece estos extras de prueba:

```sh
adb shell am start -n com.yefersonquispe.dinex/com.example.dinex.MainActivity --es dinex_debug_phrase 'Registra 20 soles en comida'
adb shell am start -n com.yefersonquispe.dinex/com.example.dinex.MainActivity --es com.example.dinex.WIDGET_ACTION EXPENSE
```

El segundo extra acepta `EXPENSE`, `INCOME`, `SAVE`, `GOALS`, `PLAN`, `HISTORY` o `YUPAY`; sustituir el valor final para probar cada acceso. La frase de voz simulada solo funciona en una app depurable y requiere una sesión activa y las condiciones del servicio. Las pruebas automatizadas de lógica no reemplazan probar cámara, permisos, voz y widgets en un teléfono. Más casos: [ANDROID_AUTOMATION.md](ANDROID_AUTOMATION.md).

## 7. Videos de demostración

La carpeta **local** `release/videos-demo/` tiene 14 videos cortos (menos de un minuto cada uno) para mostrar si la app o un servicio falla durante la presentación. **No se sube a GitHub.** No dependen de internet: conviene copiarlos antes al equipo de exposición.

| Video | Duración | Qué muestra |
| --- | --- | --- |
| `01-inicio-saldo-tema-y-racha.mp4` | 27 s | Inicio, saldo, metas, cambio de modo claro/oscuro y racha. |
| `02-movimientos-busqueda-y-filtros.mp4` | 44 s | Buscar un movimiento, filtros Gastos/Ingresos y detalle. |
| `03-registrar-y-eliminar-un-gasto.mp4` | 32 s | Botón +, registrar un gasto de S/ 5 y eliminarlo. |
| `04-pasaje-un-toque-y-deshacer.mp4` | 14 s | Pasaje con un toque, Deshacer y editar el pasaje. |
| `05-oye-dinex-voz.mp4` | 20 s | Oye Dinex: pregunta respondida en la burbuja fuera de la app y pasaje registrado por voz. |
| `06-metas-de-ahorro.mp4` | 30 s | Mis metas, detalle de cada meta y agregar ahorro. |
| `07-plan-presupuestos-y-recordatorios.mp4` | 34 s | Presupuesto diario, ajustar categorías y nuevo recordatorio. |
| `08-analisis.mp4` | 34 s | Cambio de mes, Tu ritmo, pulso del dinero, calendario y categorías. |
| `09-dinex-ia.mp4` | 29 s | Pregunta a Dinex IA y respuesta con tus datos. |
| `10-mercado-en-vivo.mp4` | 33 s | Convertidor, S/ y US$, divisas, cripto, orden y gráfico. |
| `11-consejos.mp4` | 35 s | Consejo del día, otro consejo, filtros y Aprende en 1 minuto. |
| `12-importar-y-exportar.mp4` | 51 s | Vista previa de CSV pegado y opciones de Exportar reporte. |
| `13-yupay-alcancia.mp4` | 23 s | Dinex YUPAY: último dato de la alcancía y monedas. |
| `14-perfil-e-idiomas.mp4` | 46 s | Perfil, cambio a English y Runasimi, y preferencias. |

## 8. Solución de problemas comunes

| Problema | Qué revisar |
| --- | --- |
| El APK no se instala encima | Verificar identificador de paquete, arquitectura del APK y firma. La variante debug solo comparte firma con release si existe la configuración local de firma. Usar `adb install -r`; no desinstalar sin copia de datos. |
| No aparecen movimientos después de entrar | Revisar conexión y sesión; dejar terminar la conciliación. Si el perfil no se puede leer, la app bloquea subidas para proteger la copia. Revisar `CloudSyncTest.kt` y la lógica de `DinexViewModel.kt` antes de tocar datos. |
| Dinex IA no responde | Comprobar conexión, sesión, cupo y configuración del proxy. En Android, Gemini Nano requiere un equipo compatible; si no lo hay, se usa la ruta de nube configurada. |
| La boleta lee un monto incorrecto | Mejorar luz/enfoque, revisar los datos propuestos y corregirlos antes de guardar. El OCR no garantiza una lectura exacta. |
| Oye Dinex o la burbuja no aparecen | Activar la función desde la app y conceder micrófono y superposición. Revisar restricciones de batería del fabricante. Un cierre forzado puede exigir activación nueva. |
| No se capturan avisos de Yape/Plin | Conceder acceso a notificaciones, comprobar que el aviso tenga texto y monto visibles y reconectar el lector si corresponde. Las sugerencias requieren revisión. |
| No llega la alerta de ahorro | En Android 13+ conceder notificaciones. WorkManager puede retrasarse por batería; si ya se ahorró ese día, el aviso se cancela. |
| No hay mapa o cotizaciones | Revisar internet. Para mapa de gastos, conceder ubicación; las calles del mapa se descargan de la red. |
| No se importa un archivo | Confirmar formato `.xlsx`, `.csv`, `.tsv` o CSV `.txt`, tamaño y columnas. `.xls` antiguo no está admitido. Leer las advertencias de la vista previa; ver [IMPORT_EXPORT.md](IMPORT_EXPORT.md). |
| YUPAY indica sin conexión o sin vínculo | Revisar ESP32, servicio Node-RED, red y autorización de la cuenta. El acceso sin sesión se rechaza; ver [YUPAY_SERVIDOR.md](YUPAY_SERVIDOR.md). |
| La web no abre una ruta o `/alcancia/` | Revisar distribución JS, reglas SPA y prioridad del proxy Nginx; ver [NGINX_DINEX.md](NGINX_DINEX.md). |

