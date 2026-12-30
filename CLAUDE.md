# NetFlow

Monitor de tráfico de red para Android. Kotlin, Jetpack Compose y Material 3 Expressive.

## Comandos

- Compilar: `./gradlew :app:compileDebugKotlin`
- Lint: `./gradlew :app:lintDebug`. Debe terminar con 0 errores.
- Release: `./gradlew :app:assembleRelease`. Firma con `app/key.properties`; si falta, usa la clave de debug sin avisar.
- Pruebas: `./gradlew :app:testDebugUnitTest`. Cubren el conteo de tráfico, la velocidad por app, el ciclo del límite y el test de velocidad, no la interfaz. Un cambio se verifica con ellas, pasando lint y probándolo en un dispositivo.

## Interfaz

- Antes de escribir o revisar Compose, cargar la skill global `android-m3-expressive`.
- `material3` (1.5.0) sale del BOM estable `compose-bom`, sin versión propia en el catálogo. Al subir el BOM, seguir la referencia de migración de esa skill y proponer los cambios antes de aplicarlos.
- Iconos: salvo el del launcher y el de la notificación, todos son de Lucide (1.96.0), convertidos a vector drawable en `res/drawable/ic_<nombre_en_lucide>.xml` con trazo de 2 y sin relleno, y usados con `ImageVector.vectorResource(R.drawable.ic_<nombre>)`. Solo `ic_play` e `ic_square` van rellenos. No añadir `material-icons-core` ni `material-icons-extended`.
- Los iconos van solos, sin una forma de color detrás.
- Al añadir una dependencia, una fuente o un juego de iconos, sumarlo a la lista de `ui/screens/about/LicensesScreen.kt`.
- Los textos de la interfaz van en español, escritos en el propio composable. No hay `strings.xml` que mantener.

## Código

- `minSdk` es 26. Cualquier API posterior necesita una comprobación de `Build.VERSION.SDK_INT`; lint la exige con `NewApi`.
- `compileSdk` es 37.1 porque lo pide Compose UI 1.13. `targetSdk` sigue en 36.
- Inyección de dependencias manual en `data/AppContainer.kt`. No añadir Hilt.
- Room exporta el esquema a `app/schemas/`. Un cambio de esquema sube `version`, añade su migración y commitea el JSON generado.
- En `NetFlowMonitorService`, el fallback a `WifiManager.connectionInfo` está deprecado a propósito: en muchos dispositivos es lo único que devuelve el SSID real. No quitarlo.
- El test de velocidad (`core/speedtest/Ndt7SpeedTest.kt`) es un cliente propio de ndt7: el de M-Lab para Android no publica versiones y depende de OkHttp 4.9. Su política de uso exige pedir permiso antes de la primera prueba, mantener publicado `PRIVACY.md` y no pasar de 40 pruebas al día. Ese máximo lo aplica M-Lab, que responde 204, y la pantalla lo avisa. No lanzar pruebas automáticas.
- El servicio de monitoreo es de tipo `specialUse`. No volver a `dataSync`: desde Android 15 ese tipo se corta a las 6 horas y no puede arrancarse desde `BOOT_COMPLETED`.

## Commits y changelog

- Conventional commits en español con ortografía correcta, tildes incluidas: `fix(monitoring): reiniciar contadores de notificación`. El historial antiguo las omite; no imitarlo.
- `CHANGELOG.md` sigue Keep a Changelog en español. Las entradas antiguas tampoco llevan tildes; las nuevas sí.
- Las skills se mantienen globales. No añadir copias al repo.

## Releases

Usar la skill global `/android-release`. Lo que esa skill no puede deducir:

- `versionCode` y `versionName` están en `app/build.gradle.kts` y se suben a mano.
- El tag debe ser `v` más el `versionName` exacto. La app compara ese tag con su versión instalada para avisar de actualizaciones.
- El APK se adjunta como `netflow_vX.Y.Z_release.apk`.

## Seguridad

- No commitear `app/key.properties` ni ningún `*.jks` o `*.keystore`.
