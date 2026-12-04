# Despliegue de DINEX en un servidor

Guía paso a paso para publicar DINEX: la **web** en un servidor Linux con Nginx, el **servidor de IA** en Firebase y la **app Android** en Google Play. Al final están los diagramas del proyecto.

> Ningún secreto va en el repositorio: `local.properties`, `google-services.json`, `keystore.properties`, el archivo `.jks` y la clave de Gemini se configuran solo en el equipo o servidor de quien despliega.

## Contenido

1. [Arquitectura del despliegue](#1-arquitectura-del-despliegue)
2. [Requisitos](#2-requisitos)
3. [Preparar el proyecto](#3-preparar-el-proyecto)
4. [Desplegar el servidor de IA y las reglas (Firebase)](#4-desplegar-el-servidor-de-ia-y-las-reglas-firebase)
5. [Compilar la web](#5-compilar-la-web)
6. [Preparar el servidor Linux](#6-preparar-el-servidor-linux)
7. [Subir la web al servidor](#7-subir-la-web-al-servidor)
8. [Configurar Nginx y HTTPS](#8-configurar-nginx-y-https)
9. [Publicar la app Android en Google Play](#9-publicar-la-app-android-en-google-play)
10. [Verificar el despliegue](#10-verificar-el-despliegue)
11. [Actualizar una versión](#11-actualizar-una-versión)
12. [Diagramas del proyecto](#12-diagramas-del-proyecto)

## 1. Arquitectura del despliegue

| Parte | Dónde corre | Dirección |
| --- | --- | --- |
| Web (Kotlin/JS) | Servidor Linux con Nginx y HTTPS | `https://dinex.tecsup20.site` |
| Cuentas y datos en la nube | Firebase Authentication y Cloud Firestore (`users/{uid}`) | proyecto `dinex-63ed4` |
| Servidor de Dinex IA | Firebase Cloud Function `dinexAi` (Node.js 22) | `https://us-central1-dinex-63ed4.cloudfunctions.net/dinexAi` |
| Alcancía DINEX YUPAY | Node-RED en el mismo servidor, detrás de `/alcancia/` | `https://dinex.tecsup20.site/alcancia/` |
| App Android | Google Play (prueba cerrada) | paquete `com.yefersonquispe.dinex` |

```mermaid
flowchart LR
    U[Usuario] -->|HTTPS| N[Nginx<br/>dinex.tecsup20.site]
    N -->|archivos estáticos| W[/srv/dinex/web/]
    N -->|/alcancia/| R[Node-RED :1880]
    U -->|App Android| P[Google Play]
    W --> F[Firebase Auth + Firestore]
    P --> F
    W --> IA[Cloud Function dinexAi]
    P --> IA
    IA --> G[Google Gemini]
```

## 2. Requisitos

**En la PC donde se compila**

- JDK 17 o superior y Android Studio (el proyecto trae Gradle Wrapper).
- Android SDK 36.
- Node.js 22 (para la Cloud Function).
- Git.

**En el servidor**

- Ubuntu 22.04 o superior (o Debian), con acceso SSH y `sudo`.
- Un dominio que apunte a la IP del servidor (registro DNS tipo A).
- Puertos 80 y 443 abiertos.

**Cuentas**

- Proyecto de Firebase con plan Blaze (necesario para Cloud Functions).
- Cuenta de desarrollador de Google Play.

## 3. Preparar el proyecto

```bash
git clone https://github.com/yefersonquispe-cloud/DINEX.git
cd DINEX
```

1. Crea `local.properties` en la raíz con la ruta del SDK y la clave web de Firebase (Firebase Console → Configuración del proyecto → General):

   ```properties
   sdk.dir=/ruta/a/Android/Sdk
   FIREBASE_WEB_API_KEY=tu_clave_web_de_firebase
   DINEX_AI_PROXY_URL=https://us-central1-dinex-63ed4.cloudfunctions.net/dinexAi
   ```

2. Descarga `google-services.json` desde Firebase Console (app Android) y colócalo en `androidApp/`.

3. Comprueba que todo compila y que las pruebas pasan:

   ```bash
   ./gradlew :shared:testAndroidHostTest
   ```

## 4. Desplegar el servidor de IA y las reglas (Firebase)

La clave de Gemini vive solo en Secret Manager; la app nunca la lleva dentro.

```bash
cd functions && npm install && cd ..
npx -y firebase-tools@15.35.0 login
npx -y firebase-tools@15.35.0 functions:secrets:set GEMINI_API_KEY --project dinex-63ed4
npx -y firebase-tools@15.35.0 deploy --only functions,firestore:rules --project dinex-63ed4
```

Al terminar, la consola muestra la URL de `dinexAi`. Esa URL va en `DINEX_AI_PROXY_URL` de `local.properties` (paso 3).

## 5. Compilar la web

```bash
./gradlew :webApp:jsBrowserDistribution
```

El resultado queda en `webApp/build/dist/js/productionExecutable/` (contiene `index.html`, los `.js` y los recursos).

Para probarla antes en local:

```bash
./gradlew :webApp:jsBrowserDevelopmentRun
```

## 6. Preparar el servidor Linux

Conéctate por SSH e instala Nginx y Certbot:

```bash
ssh usuario@IP_DEL_SERVIDOR
sudo apt update && sudo apt install -y nginx certbot python3-certbot-nginx
sudo mkdir -p /srv/dinex/web
sudo chown -R $USER:$USER /srv/dinex/web
```

Si el servidor usa firewall (UFW):

```bash
sudo ufw allow 'Nginx Full'
sudo ufw allow OpenSSH
```

## 7. Subir la web al servidor

Desde la PC donde compilaste:

```bash
scp -r webApp/build/dist/js/productionExecutable/* usuario@IP_DEL_SERVIDOR:/srv/dinex/web/
```

## 8. Configurar Nginx y HTTPS

1. Obtén el certificado TLS gratuito de Let's Encrypt:

   ```bash
   sudo certbot certonly --nginx -d dinex.tecsup20.site
   ```

2. Crea el sitio con la configuración de [NGINX_DINEX.md](NGINX_DINEX.md) (redirección a HTTPS, cabeceras de seguridad, caché, proxy de `/alcancia/` y ruta SPA):

   ```bash
   sudo nano /etc/nginx/sites-available/dinex
   sudo ln -s /etc/nginx/sites-available/dinex /etc/nginx/sites-enabled/
   ```

3. Valida y recarga:

   ```bash
   sudo nginx -t
   sudo systemctl reload nginx
   ```

El proxy de la alcancía (Node-RED en el puerto 1880) se explica en [YUPAY_SERVIDOR.md](YUPAY_SERVIDOR.md).

## 9. Publicar la app Android en Google Play

1. Crea `keystore.properties` en la raíz (no se sube a Git) con los datos de tu clave de carga:

   ```properties
   storeFile=ruta/a/tu-clave.jks
   storePassword=********
   keyAlias=tu_alias
   keyPassword=********
   ```

2. Sube `versionCode` y `versionName` en `androidApp/build.gradle.kts` (versión actual: 1.8.0, versionCode 11).

3. Genera el paquete firmado:

   ```bash
   ./gradlew :androidApp:bundleRelease
   ```

   El archivo queda en `androidApp/build/outputs/bundle/release/`.

4. En Play Console → **Pruebas → Prueba cerrada**, crea una versión, sube el `.aab` y envíala a revisión. Los datos de la ficha, permisos y seguridad están en [GOOGLE_PLAY.md](GOOGLE_PLAY.md).

## 10. Verificar el despliegue

| Prueba | Resultado esperado |
| --- | --- |
| Abrir `http://dinex.tecsup20.site` | Redirige a `https://` y muestra el candado |
| Abrir `https://dinex.tecsup20.site` | Carga DINEX y permite iniciar sesión con Google |
| Recargar una pantalla interna | No da 404 (ruta SPA) |
| `https://dinex.tecsup20.site/alcancia/api/estado` sin sesión | Responde **401** |
| Preguntar algo a Dinex IA | Responde (la Function valida la sesión) |
| Instalar desde el enlace de la prueba cerrada | La app abre y sincroniza los datos de la cuenta |

## 11. Actualizar una versión

```bash
git pull
./gradlew :webApp:jsBrowserDistribution
scp -r webApp/build/dist/js/productionExecutable/* usuario@IP_DEL_SERVIDOR:/srv/dinex/web/
```

No hace falta reiniciar Nginx: los `.html` y `.js` se sirven con `no-cache`. Para Android, sube el `versionCode`, genera un nuevo `.aab` y súbelo a Play Console.

## 12. Diagramas del proyecto

### Diagrama de arquitectura

Capas de DINEX: plataformas (Android, web, iOS), presentación con Compose y ViewModels, lógica de negocio y datos en el módulo `shared`, y persistencia y servicios (SQLite, Firebase, Cloud Function de IA, Nginx).

![Diagrama de arquitectura de DINEX](diagramas/Arquitectura_DINEX.png)

### Modelo Entidad-Relación (MER)

Entidades del usuario: ingresos, gastos, metas, límites y categorías. Los datos se guardan en SQLite y se respaldan en Firestore bajo `users/{uid}`.

![Diagrama MER de DINEX](diagramas/MER_DINEX.png)

### Cronograma (GANTT)

Diez semanas de proyecto, organizadas en cinco Sprints de dos semanas.

![Diagrama GANTT de DINEX](diagramas/GANTT_DINEX.png)

| Sprint | Fechas | Objetivo |
| --- | --- | --- |
| Sprint 1 | 17/09 – 30/09 | MVP: registro de ingresos y gastos y saldo |
| Sprint 2 | 01/10 – 14/10 | Control de límites, alertas y metas |
| Sprint 3 | 15/10 – 28/10 | Analítica: historial, gráficos y gastos hormiga |
| Sprint 4 | 29/10 – 11/11 | Comparación de periodos y cuentas en la nube |
| Sprint 5 | 12/11 – 25/11 | Importar Excel, escáner, voz, IA y publicación en Google Play |
| Incremento final | 26/11 – 03/12 | Versión 1.8.0 en la prueba cerrada |
