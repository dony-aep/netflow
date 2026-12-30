# NetFlow

Aplicación Android nativa que mide en tiempo real la velocidad y el consumo de datos en WiFi y red móvil. Mantiene una notificación con la velocidad, guarda un historial diario y avisa al superar el límite de datos.

Desarrollada en **Kotlin** con **Jetpack Compose** y **Material 3 Expressive**.

## Capturas de pantalla

<p align="center">
  <img src="docs/screenshots/home-screen.png" width="250" alt="Inicio"/>
  <img src="docs/screenshots/speed-test-screen.png" width="250" alt="Test de velocidad"/>
  <img src="docs/screenshots/history-screen.png" width="250" alt="Historial"/>
</p>

| Inicio | Test de velocidad | Historial |
|:------:|:-----------------:|:---------:|
| Velocidad en vivo, consumo de hoy y límite | Bajada, subida y latencia de la conexión | El mes en un calendario, con el día más alto |

<p align="center">
  <img src="docs/screenshots/day-detail-screen.png" width="250" alt="Detalle de un día"/>
  <img src="docs/screenshots/live-apps-screen.png" width="250" alt="Apps gastando internet"/>
  <img src="docs/screenshots/settings-screen.png" width="250" alt="Ajustes"/>
</p>

| Detalle de un día | Apps gastando internet | Ajustes |
|:-----------------:|:----------------------:|:-------:|
| Reparto entre WiFi y móvil, y consumo de cada app | Velocidad de cada app en este momento | Tema, unidad de velocidad y límite de datos |

Las capturas usan datos de demostración.

## Características principales

- Velocidad de bajada y de subida en vivo, en bytes/s o bits/s. Se mide cada segundo con la pantalla encendida y cada 15 con ella apagada.
- Una figura que cambia de forma con la velocidad: casi redonda en reposo, ondulada cuando hay tráfico.
- Notificación persistente con la velocidad dibujada en el icono. Se puede ocultar en la pantalla de bloqueo.
- Consumo de hoy repartido entre WiFi y datos móviles.
- Historial con calendario por mes y resúmenes de 7 días, 30 días y 3 meses.
- Consumo por app, separado en WiFi y datos móviles: el de cada día y el de este momento, que se actualiza cada 15 segundos.
- Test de velocidad de bajada, subida y latencia, por WiFi o datos móviles, con los servidores de [M-Lab](https://www.measurementlab.net/).
- Historial de los tests hechos, con la media por WiFi y por datos móviles.
- Cierre completo desde Ajustes: detiene el monitoreo y termina el proceso. Al abrir la app, el monitoreo vuelve a empezar.
- Límite mensual de datos móviles con día de inicio de ciclo y aviso al superarlo.
- Monitoreo en segundo plano con un servicio en primer plano. Si estaba activo, se retoma al reiniciar el teléfono.
- Consulta de versiones nuevas en GitHub Releases desde la propia app.
- Tema claro, oscuro o el del sistema, con Dynamic Color en Android 12 o superior.
- Tipografía Google Sans y Google Sans Code.

## Stack tecnológico

| Capa | Tecnología |
|------|-----------|
| UI | Jetpack Compose + Material 3 Expressive |
| Navegación | Navigation Compose |
| Estado | StateFlow + ViewModel |
| Persistencia | Room + DataStore Preferences |
| Concurrencia | Kotlin Coroutines |
| Red | TrafficStats, NetworkStatsManager y ConnectivityManager |
| Test de velocidad | Protocolo ndt7 de M-Lab sobre OkHttp |
| Actualizaciones | GitHub Releases API |
| Build | Gradle KTS + KSP |

## Requisitos

- Mínimo: Android 8.0 (API 26).
- Recomendado: Android 12 (API 31) o superior, para Dynamic Color.
- Target SDK: API 36 (Android 16).

## Permisos

### Solicitados al usuario

| Permiso | Tipo | Motivo |
|---------|------|--------|
| `POST_NOTIFICATIONS` (Android 13+) | Necesario | Mostrar la velocidad y los avisos |
| `ACCESS_FINE_LOCATION` | Opcional | Leer el nombre de la red WiFi |
| `ACCESS_BACKGROUND_LOCATION` (Android 10+) | Opcional | Seguir leyendo ese nombre con la app en segundo plano |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Opcional | Evitar que el sistema corte el servicio |
| `PACKAGE_USAGE_STATS` | Opcional | Leer el consumo de cada app. Se activa en Ajustes del sistema, en «Acceso a datos de uso» |

### Otros permisos declarados

`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `ACCESS_COARSE_LOCATION`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `RECEIVE_BOOT_COMPLETED`

## Privacidad

- El consumo se guarda solo en el teléfono, en Room. La copia de seguridad de Android no lo incluye, salvo al pasar los datos de un teléfono a otro.
- Los ajustes se guardan en DataStore y sí entran en la copia de seguridad de Android.
- La app se conecta a internet en dos casos: al abrir Actualizaciones, para leer en la API de GitHub la última versión publicada, y al hacer un test de velocidad.
- El test de velocidad usa los servidores de M-Lab, que publica cada resultado con la IP pública, la fecha y la hora. La app lo explica y pide permiso antes de la primera prueba.
- La ubicación sirve para leer el nombre de la red WiFi, porque Android no lo entrega sin ese permiso. La app no la guarda ni la envía.
- El consumo por app se lee del registro de Android mientras la app está abierta. NetFlow no lo guarda ni lo envía.
- No lleva analíticas ni publicidad.

El detalle está en la [política de privacidad](PRIVACY.md).

## Arquitectura

```
app/src/main/java/com/donyaep/netflow/
├── core/
│   ├── monitoring/       # Servicio, contabilidad del tráfico, ciclo de facturación, arranque tras reinicio
│   ├── notification/     # Notificación e icono de velocidad
│   ├── speedtest/        # Cliente ndt7 y estabilidad de la conexión
│   ├── usage/            # Acceso a datos de uso y velocidad por app
│   └── update/           # Consulta a GitHub Releases
├── data/
│   ├── local/            # Room, DataStore, TrafficStats, NetworkStatsManager
│   ├── model/            # AppSettings, AppUsage, DailyUsage, SpeedTestResult, TrafficSnapshot
│   └── repository/       # Repositorios de ajustes, consumo diario, consumo por app, tests de velocidad y tráfico
└── ui/
    ├── components/       # Figura de pulso, reparto WiFi/móvil, filas y ventanas compartidas
    ├── navigation/       # NavHost y destinos
    ├── screens/          # Inicio, Test de velocidad, Historial, Ajustes, Permisos y batería, Actualizaciones, Ayuda, Acerca de, Licencias
    └── theme/            # Color, Shape, Type, Theme
```

## Uso rápido

1. Instala la app.
2. Acepta el permiso de notificaciones. El monitoreo empieza al abrir la app.
3. Para ver el nombre de la red WiFi, entra en Ajustes > Permisos y batería, concede la ubicación y elige «Permitir todo el tiempo».
4. En esa misma pantalla, excluye la app de la optimización de batería para que el sistema no corte el servicio.

## Solución de problemas

### El nombre de la red WiFi no aparece

- Verifica que la ubicación del sistema esté activada.
- Confirma el permiso de ubicación y, para el segundo plano, la opción «Permitir todo el tiempo».
- Revisa que la app no tenga restricciones de batería.

### No deja activar el acceso a datos de uso

Desde Android 15 el sistema puede bloquear este acceso en las apps instaladas con una APK. Abre la información de la app, toca el menú ⋮ y elige «Permitir ajustes restringidos».

### El servicio se detiene en segundo plano

- Excluye la app de la optimización de batería.
- Evita los modos agresivos de ahorro de energía del fabricante.

## Desarrollo

```bash
# Compilar debug
./gradlew :app:assembleDebug

# Ejecutar las pruebas unitarias
./gradlew :app:testDebugUnitTest

# Lint
./gradlew :app:lintDebug
```

La build de depuración se instala como `com.donyaep.netflow.debug`, así que convive en el mismo teléfono con la release.

## Build de release

```bash
./gradlew :app:assembleRelease
```

La APK se genera en `app/build/outputs/apk/release/`.

Para firmarla hace falta `app/key.properties`, que no está en el repositorio:

```properties
storeFile=ruta/al/keystore.jks
storePassword=...
keyAlias=...
keyPassword=...
```

`storeFile` se resuelve desde la carpeta `app/`. Si el archivo falta, Gradle firma la release con la clave de depuración.

## Instalación

1. Descarga la APK desde [GitHub Releases](https://github.com/dony-aep/netflow/releases).
2. Instálala en el dispositivo.
3. Concede los permisos al abrir la app.

## Licencia

MIT. Ver [LICENSE](LICENSE).

Las licencias de los iconos, las fuentes y las librerías están en [`app/src/main/res/raw`](app/src/main/res/raw) y en la app, en Acerca de > Licencias.
