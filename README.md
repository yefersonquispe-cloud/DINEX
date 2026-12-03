<div align="center">

# DINEX – Asistente Inteligente de Finanzas Personales

**Tu dinero, con propósito.**

![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/Compose-Multiplatform-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![iOS](https://img.shields.io/badge/iOS-18.2%2B-000000?logo=apple&logoColor=white)
![Web](https://img.shields.io/badge/Web-JS%20%7C%20Wasm-F7DF1E?logo=webassembly&logoColor=black)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore-FFCA28?logo=firebase&logoColor=black)
![Gemini](https://img.shields.io/badge/IA-Google%20Gemini-8E75B2?logo=googlegemini&logoColor=white)
[![Video demo](https://img.shields.io/badge/Video%20demo-YouTube-FF0000?logo=youtube&logoColor=white)](https://youtu.be/N4qfPjO_xYE)

[Demo web](https://dinex.tecsup20.site) · [Vitrina](https://vitrina.xrlabs.lat/proyectos/dinex-asistente-inteligente-de-finanzas-personales) · [Repositorio](https://github.com/yefersonquispe-cloud/DINEX)

</div>

## Contenido

- [Descripción](#descripción)
- [Funciones principales](#funciones-principales)
- [Capturas](#capturas)
- [Tecnología y arquitectura](#tecnología-y-arquitectura)
- [Dinex IA y captura inteligente](#dinex-ia-y-captura-inteligente)
- [Requisitos y ejecución](#requisitos-y-ejecución)
- [Seguridad y privacidad](#seguridad-y-privacidad)
- [Documentación](#documentación)
- [Equipo y desarrollo](#equipo-y-desarrollo)

## Descripción

DINEX ayuda a estudiantes y jóvenes trabajadores de 18 a 25 años a registrar, entender y planificar sus finanzas personales. Está orientado al uso cotidiano de efectivo y pagos con Yape o Plin en el Perú, con un piloto en Tecsup Arequipa. Reúne movimientos, presupuestos, metas de ahorro y recomendaciones en una interfaz para Android, iOS y web.

| Recurso | Enlace |
| --- | --- |
| Demo web | [dinex.tecsup20.site](https://dinex.tecsup20.site) |
| Ficha en Vitrina | [vitrina.xrlabs.lat](https://vitrina.xrlabs.lat/proyectos/dinex-asistente-inteligente-de-finanzas-personales) |
| Video demostrativo (YouTube) | [youtu.be/N4qfPjO_xYE](https://youtu.be/N4qfPjO_xYE) |

## Funciones principales

| Área | Funciones |
| --- | --- |
| Registro | Ingresos y gastos con registro rápido; captura de comprobantes con cámara, OCR de ML Kit y revisión antes de guardar; dictado y comandos «Oye Dinex» en Android. |
| Automatización Android | Lectura opcional de notificaciones de pagos, incluidos Yape y Plin, con sugerencias para revisar e importar; widgets de saldo, presupuesto y metas. Requiere permisos concedidos por la persona. |
| Planificación | Saldo Diario Seguro, presupuestos por categoría, recordatorios de pago y metas de ahorro. |
| Análisis | Gráficos por categoría, gastos hormiga y mapa de calor de gastos por ubicación cuando se concede el permiso. |
| Motivación | Rachas, medallas, mascota, temas de temporada y saludo de cumpleaños. |
| Información | Puntaje de salud financiera y consejos calculados con los datos registrados; cotizaciones de divisas, metales y criptomonedas, con convertidor. Los precios de mercado requieren conexión. |
| Portabilidad | Importación de `.xlsx`, `.csv`, `.tsv` y CSV en `.txt` con vista previa; exportación de reportes Excel, CSV y PDF. |
| Experiencia | Guía interactiva, modos claro y oscuro e interfaz en español, inglés y runasimi (`es`, `en`, `qu`); los textos sin traducción muestran español. |

El almacenamiento es **local primero**. Las cuentas con sesión de Firebase pueden sincronizar su perfil financiero con Cloud Firestore; las funciones que consultan servicios externos requieren internet. La lectura de notificaciones de otras aplicaciones, la escucha con burbuja y los widgets son capacidades específicas de Android.

## Capturas

Cada imagen muestra la misma pantalla en modo claro y oscuro.

<table>
  <tr>
    <td align="center"><img src="docs/capturas/01-inicio.jpg" alt="Inicio de DINEX en modo claro y oscuro" width="390"><br><sub>Inicio: saldo, ahorros y registro rápido</sub></td>
    <td align="center"><img src="docs/capturas/02-movimientos.jpg" alt="Movimientos en modo claro y oscuro" width="390"><br><sub>Movimientos: búsqueda, filtros e importar/exportar</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/capturas/03-plan.jpg" alt="Plan en modo claro y oscuro" width="390"><br><sub>Plan: presupuesto por categoría</sub></td>
    <td align="center"><img src="docs/capturas/04-analisis.jpg" alt="Análisis en modo claro y oscuro" width="390"><br><sub>Análisis: categorías y gastos hormiga</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/capturas/05-metas.jpg" alt="Metas en modo claro y oscuro" width="390"><br><sub>Metas de ahorro</sub></td>
    <td align="center"><img src="docs/capturas/06-ia.jpg" alt="Dinex IA en modo claro y oscuro" width="390"><br><sub>Dinex IA</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/capturas/07-mercado.jpg" alt="Mercado en modo claro y oscuro" width="390"><br><sub>Mercado en vivo y convertidor</sub></td>
    <td align="center"><img src="docs/capturas/08-consejos.jpg" alt="Consejos en modo claro y oscuro" width="390"><br><sub>Consejos y salud financiera</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/capturas/09-perfil.jpg" alt="Perfil en modo claro y oscuro" width="390"><br><sub>Perfil: idioma y apariencia</sub></td>
    <td></td>
  </tr>
</table>

## Tecnología y arquitectura

- **Kotlin Multiplatform** comparte interfaz, modelos, repositorio y lógica de negocio entre Android, iOS y web. `webApp` configura destinos JavaScript y WebAssembly (Wasm/JS).
- **Compose Multiplatform y Material Design 3** construyen la interfaz. La presentación usa un `DinexViewModel` con `StateFlow`; `DinexRepository` coordina la persistencia.
- **Persistencia local:** SQLite en Android e iOS; `localStorage` en la web. **Nube:** Firebase Authentication y Cloud Firestore mediante peticiones HTTPS para cuentas y copia del perfil.
- **Integraciones Android:** reconocimiento de texto, etiquetas y códigos de barras con ML Kit; captura de cámara mediante el contrato `TakePicture`; `SpeechRecognizer`, `NotificationListenerService` y widgets del sistema.
- **Servidor de IA:** `functions/` contiene una Firebase Cloud Function de segunda generación en Node.js 22. **Dinex YUPAY** se comunica con un servidor Node-RED mediante HTTPS.

```mermaid
flowchart TD
    UI[Compose Multiplatform<br/>Android · iOS · web] --> VM[DinexViewModel / StateFlow]
    VM --> Repo[DinexRepository]
    Repo --> Local[(SQLite Android/iOS<br/>localStorage web)]
    Repo <--> Cloud[Firebase Auth + Cloud Firestore]
    UI --> Capture[Captura: OCR, voz y notificaciones<br/>según plataforma]
    UI --> Assistant[Dinex IA]
    Assistant --> Nano[Gemini Nano en Android compatible]
    Assistant --> Proxy[Cloud Function, si se configura el proxy]
    Assistant --> Other[Firebase AI Logic en Android<br/>o ruta web/iOS configurada]
    Proxy --> Gemini[Google Gemini]
    Other --> Gemini
    UI --> Yupay[DINEX YUPAY · Node-RED · ESP32]
```

```text
.
├── androidApp/           # Aplicación, servicios y widgets de Android
├── iosApp/               # Proyecto de Xcode y configuración de iOS
├── webApp/               # Entrada y recursos de la web JS/Wasm
├── shared/
│   └── src/
│       ├── commonMain/   # UI Compose, ViewModel, modelos y repositorio
│       ├── androidMain/  # Integraciones Android
│       ├── iosMain/      # Integraciones iOS
│       ├── jsMain/       # Integraciones JavaScript
│       └── wasmJsMain/   # Integraciones WebAssembly
├── functions/            # Endpoint seguro de Dinex IA
└── docs/                 # Guías técnicas y capturas
```

### Dinex IA y captura inteligente

Dinex IA responde preguntas sobre el resumen financiero de la sesión. En Android intenta usar **Gemini Nano** mediante ML Kit GenAI/AICore cuando el dispositivo y el modelo están disponibles; si esa generación falla, usa la ruta de nube configurada. Con `DINEX_AI_PROXY_URL`, la app envía la pregunta, el contexto y hasta seis turnos recientes a la Cloud Function. Esta valida el token de Firebase, aplica un límite de **tres consultas de chat por día y usuario** y consulta Gemini con una credencial guardada en Secret Manager. Los errores del servidor no consumen el cupo. La Function también admite análisis visual de comprobantes con un límite separado.

Sin proxy, Android utiliza **Firebase AI Logic** con App Check (Play Integrity en publicación y proveedor de depuración en desarrollo). El código conserva una ruta de prueba con clave directa en el APK, activable solo mediante configuración local; no corresponde a una distribución pública. En web, si no hay proxy ni credencial web configurada, el asistente ofrece respuestas locales basadas en el resumen financiero. iOS puede usar la Function configurada o una credencial local de Gemini. La disponibilidad de cada ruta depende de su configuración y de la conexión.

Para registrar comprobantes, Android toma una foto, reconoce texto con **ML Kit OCR**, interpreta montos y datos del comprobante y puede complementar el resultado con Gemini. La persona revisa y corrige el movimiento antes de guardarlo. La voz usa el reconocimiento del sistema; no se presenta como transcripción sin conexión garantizada.

### DINEX YUPAY

DINEX YUPAY integra una **alcancía física con ESP32**. La app y la web consultan un servicio Node-RED autenticado con la sesión de Firebase para mostrar monedas, total e historial, y permiten asociar lo ahorrado a una meta. El código reconoce seis denominaciones de monedas peruanas. El acceso al dispositivo está restringido a cuentas autorizadas por el servidor; el detalle de despliegue está en [YUPAY_SERVIDOR.md](docs/YUPAY_SERVIDOR.md).

## Requisitos y ejecución

| Componente | Requisito |
| --- | --- |
| Compilación | JDK 17 o superior, Gradle Wrapper incluido y Android Studio compatible con Android Gradle Plugin 9.0.1. |
| Android | Android SDK 36; dispositivo o emulador desde Android 8.0 (API 26). |
| iOS | macOS con Xcode; el proyecto declara iOS 18.2 como versión mínima. |
| Functions | Node.js 22 si se desarrolla o despliega el servidor de IA. |

1. Abra la raíz del proyecto en Android Studio y configure el SDK mediante el `local.properties` de su equipo.
2. Configure la app Android en Firebase y coloque su `google-services.json` local en `androidApp/`. Este archivo no forma parte del repositorio. Si usa otro proyecto Firebase, alinee también la configuración de autenticación y nube del código.
3. Para ejecutar la app, agregue la clave web de Firebase a `local.properties` en la raíz del proyecto. Obténgala en Firebase Console → Configuración del proyecto → General → «Clave de API web» del proyecto, o solicítela al equipo. Por ejemplo, use este valor de muestra:

   ```properties
   FIREBASE_WEB_API_KEY=tu_clave_web_de_firebase
   ```

   Sin esta clave, la app abre, pero el inicio de sesión y la sincronización en la nube no funcionarán.
4. Si necesita Dinex IA, configure únicamente en su entorno los nombres de ajuste que correspondan: `DINEX_AI_PROXY_URL` para la Function; `GEMINI_API_KEY` y `GEMINI_KEY_IN_APK` para la ruta Android de prueba; `GEMINI_WEB_API_KEY` para la ruta web directa. Prefiera el proxy para evitar incluir una credencial de Gemini en los clientes. La Function obtiene `GEMINI_API_KEY` de Secret Manager.
5. Compile o instale Android desde la raíz:

   ```bash
   ./gradlew :androidApp:assembleDebug
   ./gradlew :androidApp:installDebug
   ```

6. Para iOS, abra `iosApp/iosApp.xcodeproj` en Xcode, seleccione un simulador o dispositivo y ejecute el esquema `iosApp`. `iosApp/Configuration/Config.xcconfig` incluye opcionalmente `Secrets.xcconfig`; si necesita la ruta directa de Gemini en iOS, cree ese archivo local con el nombre de ajuste `GEMINI_API_KEY`. No hay plantilla de secretos en el repositorio.
7. Para la web JavaScript, ejecute el servidor de desarrollo o genere la distribución:

   ```bash
   ./gradlew :webApp:jsBrowserDevelopmentRun
   ./gradlew :webApp:jsBrowserDevelopmentExecutableDistribution
   ```

   El módulo también define el destino Wasm; para su distribución, la guía de importación y exportación documenta `:webApp:wasmJsBrowserDistribution`.

Para ejecutar las pruebas de la lógica compartida en Android:

```bash
./gradlew :shared:testAndroidHostTest
```

## Seguridad y privacidad

- Las credenciales privadas y archivos de configuración local deben permanecer fuera del control de versiones. `.gitignore` excluye `local.properties`, `google-services.json`, `keystore.properties`, archivos de firma y `Secrets.xcconfig`. No copie valores de credenciales al README ni a incidencias públicas.
- La clave web de Firebase ya no figura en el código fuente: se lee de `local.properties` durante la compilación. Restrínjala en Google Cloud Console a la app Android y al dominio web.
- Las reglas de [Cloud Firestore](firestore.rules) limitan el acceso a `users/{uid}` al titular autenticado y restringen los reportes de IA a su autor. La Function de Dinex IA verifica la sesión antes de consultar Gemini.
- App Check protege la ruta Android de Firebase AI Logic. La Function verifica el token de sesión; su protección se basa en esa validación y en el límite del servidor.
- Las funciones opcionales de cámara, micrófono, ubicación y lectura de notificaciones solicitan permisos del sistema. Consulte la [Política de privacidad](https://yefersonquispe-cloud.github.io/DINEX/privacidad/) y la [página de eliminación de cuenta](https://yefersonquispe-cloud.github.io/DINEX/eliminar-cuenta/).

## Documentación

| Guía | Contenido |
| --- | --- |
| [PROJECT_MAP.md](docs/PROJECT_MAP.md) | Módulos, responsabilidades y puntos de entrada. |
| [DESIGN_SYSTEM.md](docs/DESIGN_SYSTEM.md) | Sistema visual y accesibilidad. |
| [IMPORT_EXPORT.md](docs/IMPORT_EXPORT.md) | Formatos, límites y flujo de transferencia. |
| [ANDROID_AUTOMATION.md](docs/ANDROID_AUTOMATION.md) | Permisos y automatización en Android. |
| [YUPAY_SERVIDOR.md](docs/YUPAY_SERVIDOR.md) | Integración y acceso a la alcancía. |
| [NGINX_DINEX.md](docs/NGINX_DINEX.md) | Publicación de la web y proxy. |
| [GOOGLE_PLAY.md](docs/GOOGLE_PLAY.md) | Preparación de publicación en Google Play. |
| [AUDITORIA_GOOGLE_PLAY.md](docs/AUDITORIA_GOOGLE_PLAY.md) | Revisión de requisitos de publicación. |

## Equipo y desarrollo

DINEX es nuestro proyecto de la carrera de **Diseño y Desarrollo de Software** en **Tecsup Arequipa** (2026-2). Lo desarrollamos en equipo y nos organizamos por sprints con Scrum.

| Integrante | Rol |
| --- | --- |
| Yeferson Rodrigo Quispe Alcasihuincha | Líder de equipo |
| Aldair Junior Illanes Apaza | Desarrollador |
| Darlyn Andre Huertas Alvaro | Desarrollador |
| Nestor Checca Quispe | Desarrollador |
| Jhordan Marius Sullca Avalos | Desarrollador |
| Boris German Tito Lipa | Desarrollador de extensión |

**Docente:** Brian Benjamin Pareja Meruvia.

## Licencia y avisos

Este es un proyecto académico. El repositorio no contiene un archivo `LICENSE` que establezca una licencia general de uso. Consulte los créditos y licencias de componentes externos en [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
