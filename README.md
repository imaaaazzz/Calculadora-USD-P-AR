<<<<<<< HEAD
# Currency Convert (PEN → ARS)

App Android nativa (Kotlin + Jetpack Compose + Material 3) que convierte **soles peruanos a pesos argentinos**:

```
ARS = (SOLES / USD venta paralelo Perú) × USD venta blue Argentina
```

Fuentes (solo valores de **venta**): `cuantoestaeldolar.pe` (Paralelo) y `cronista.com/MercadosOnline/moneda/ARSB/` (Dólar Blue).

## Cómo obtener el APK (sin abrir Android Studio)

### Opción A — GitHub Actions (recomendada)
1. Creá un repositorio en GitHub (puede ser privado) y subí esta carpeta completa.
2. Entrá a la pestaña **Actions → Build APK** (corre sola con cada push; también con *Run workflow*).
3. Al terminar, bajá el artefacto **currency-convert-apk**. Adentro están `app-release.apk` (liviano, minificado) y `app-debug.apk`.
4. Pasalo al celular, abrilo y permití "instalar apps de esta fuente". Si `release` no abriera, probá con `debug`.

En el log del paso **"Extracción en vivo de ambas cotizaciones"** vas a ver las dos cotizaciones reales leídas con el mismo código de la app. Si una fuente cambió su HTML, ese paso falla y dice cuál.

### Opción B — Android Studio
Abrí la carpeta con Android Studio (Ladybug o posterior, JDK 17) → esperá el sync → **Build ▸ Build APK(s)**.
El APK queda en `app/build/outputs/apk/debug/`.

### Opción C — Línea de comandos
Requiere JDK 17 y el Android SDK (`ANDROID_HOME`, plataforma 35):
```
./gradlew testDebugUnitTest assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

## Versiones nuevas y firma (importante)
* Subí `versionCode` (entero, +1) y `versionName` en `app/build.gradle.kts`. Con un tag (`git tag v1.0.1 && git push --tags`) el workflow además publica el APK en *Releases*.
* **Android solo deja actualizar sobre una versión instalada si el APK está firmado con la MISMA clave.** La clave de debug cambia en cada ejecución de GitHub Actions, así que sin keystore propio tenés que desinstalar antes de instalar la versión nueva. Para evitarlo, creá un keystore una vez:
  ```
  keytool -genkeypair -v -keystore release.keystore -alias currency -keyalg RSA -keysize 2048 -validity 10000
  base64 -w0 release.keystore      # pegar el resultado como secreto KEYSTORE_BASE64
  ```
  y cargá en *Settings ▸ Secrets ▸ Actions*: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. **Guardá una copia del keystore**: si lo perdés, no podés actualizar la app.
  Localmente se usan las mismas cuatro variables de entorno más `KEYSTORE_PATH`.

## Cómo funciona
| Requisito | Implementación |
|---|---|
| Actualización | Al abrir y cada 60 s **mientras la app está visible**; botón manual; reintento inmediato cuando vuelve Internet. Las dos fuentes se consultan en paralelo e independientes. |
| Valor inválido | Cada parser valida rango y coherencia (Perú: 2–10 S/ por USD y compra ≤ venta; Argentina: 100–100.000). Un fallo **nunca** pisa el último valor válido: solo marca la fuente como DESACTUALIZADA y dice cuál falló y por qué. |
| Sin Internet | Aviso SIN CONEXIÓN, se siguen usando los últimos valores guardados (DataStore) con su fecha/hora; nunca se presentan como tiempo real. |
| Precisión | `BigDecimal`, 34 dígitos en las dos operaciones, redondeo HALF_UP a 2 decimales solo en el resultado final. |
| Formato | Según la región del dispositivo (es-AR: `1.234,56`). La tecla decimal cambia según la región. |
| Otros | Copiar resultado, USD intermedio, último importe recordado, historial de las últimas 8 conversiones. |

No se usa WorkManager a propósito: actualizar en segundo plano gastaría batería y la app ya refresca al abrirse.

## Qué pasa si una página cambia
Las fuentes no tienen API pública documentada, así que se lee su HTML (`core/Parsers.kt`):
* **Cronista**: línea "Valor de venta" y el número inmediatamente siguiente.
* **cuantoestaeldolar.pe**: encabezado "Paralelo" y los dos primeros precios plausibles que lo siguen (compra, venta). La tabla de casas de cambio se ignora a propósito (trae valores basura, p. ej. 4444.444).

Si una página cambia, la app **no inventa nada**: muestra el error de esa fuente. Para arreglarlo, ajustá el parser y agregá el caso a `ParsersTest`. Revisá los términos de uso de ambos sitios si pensás distribuir la app públicamente.

## Tests
```
./gradlew testDebugUnitTest                                        # lógica pura (JVM, sin emulador)
LIVE_CHECK=1 ./gradlew testDebugUnitTest --tests "*LiveSourcesTest*" -i   # contra las páginas reales
```

## Estructura
```
app/src/main/java/app/currencyconvert/pen2ars/
  core/   Converter, AmountInput, MoneyFormatter, Parsers, History, Models   (Kotlin puro, testeado)
  data/   RateRepository (OkHttp), Storage (DataStore), Connectivity
  ui/     MainViewModel, MainScreen (Compose), Theme
```
=======
# Calculadora-USD-P-AR
>>>>>>> c846e1d60b1aed9828efb444f751aea1d8cf226e
