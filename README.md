# Cristal Widgets ✨

Widgets transparentes con estilo de cristal líquido para Android. Todo se puede ajustar: opacidad, reflejo, borde, esquinas, color del cristal, color y tamaño del texto.

| Widget | Qué muestra | Al tocarlo |
|---|---|---|
| 🕒 **Reloj** | Hora (12/24 h, con o sin segundos) y fecha | Abre tus alarmas |
| 🌤️ **Clima** | Temperatura, estado, máx/mín, sensación, humedad, viento | Lo actualiza |
| 🔋 **Batería** | Porcentaje, barra de color y si está cargando | Lo actualiza |
| 📅 **Calendario** | Tus próximos eventos | Abre el calendario |
| 📝 **Notas** | Notas rápidas | Toca una nota para tacharla, ＋ para añadir |

Todos los widgets se pueden **redimensionar** y se acomodan solos al tamaño que les des.

## Descargar e instalar

1. Ve a la sección **[Releases](../../releases)** de este repositorio.
2. Descarga el archivo `CristalWidgets-vX.Y.Z.apk` desde tu teléfono.
3. Ábrelo. Android te pedirá permiso para instalar apps de fuentes desconocidas: concédelo al navegador o al gestor de archivos.
4. Abre **Cristal Widgets**, ajusta el estilo y luego añade los widgets: mantén presionado un espacio vacío de la pantalla de inicio → **Widgets** → **Cristal Widgets**.

Requiere Android 8.0 o superior.

## Sobre el efecto de cristal

Android no permite que un widget desenfoque el fondo de pantalla que tiene detrás (a diferencia de iOS). Por eso el efecto se construye por capas: un cuerpo translúcido, un reflejo diagonal, una luz superior, una sombra interior y un borde que brilla en las esquinas. Con un fondo de pantalla colorido se ve muy bien. Si prefieres que sólo flote el texto, usa el estilo **Invisible**.

## Privacidad

- El clima usa [Open-Meteo](https://open-meteo.com): sólo se envían las coordenadas de la ciudad que eliges. No hay cuentas, claves ni anuncios.
- El calendario se lee en el teléfono y no sale de él.
- Las notas se guardan sólo en el teléfono.

## Compilar tú mismo

Con [Android Studio](https://developer.android.com/studio): **File → Open**, elige esta carpeta y pulsa ▶️.

Desde la terminal (necesitas JDK 17 y el SDK de Android):

```bash
./gradlew assembleRelease
# El APK queda en app/build/outputs/apk/release/
```

## Publicar una versión nueva en GitHub

GitHub Actions compila el APK automáticamente en cada cambio que subes. Para publicarlo en *Releases*:

```bash
git tag v1.0.0
git push origin v1.0.0
```

En unos minutos aparece la versión con el APK listo para descargar.

### Firmar los APK (recomendado)

Sin llave propia, cada versión se firma con una llave temporal distinta y quien actualice tendrá que desinstalar la anterior. Para evitarlo, crea tu llave una sola vez:

```bash
keytool -genkey -v -keystore cristal.jks -keyalg RSA -keysize 2048 -validity 10000 -alias cristal
base64 -w 0 cristal.jks > cristal.jks.txt   # en macOS: base64 -i cristal.jks -o cristal.jks.txt
```

Y en GitHub ve a **Settings → Secrets and variables → Actions** y crea estos secretos:

| Secreto | Valor |
|---|---|
| `KEYSTORE_BASE64` | El contenido de `cristal.jks.txt` |
| `KEYSTORE_PASSWORD` | La contraseña del keystore |
| `KEY_ALIAS` | `cristal` |
| `KEY_PASSWORD` | La contraseña de la llave |

Guarda `cristal.jks` en un lugar seguro y **nunca lo subas al repositorio** (el `.gitignore` ya lo excluye). Si lo pierdes, no podrás publicar actualizaciones que se instalen encima.

## Estructura del código

```
app/src/main/java/com/cristal/widgets/
├── glass/GlassRenderer.kt     ← dibuja el cristal (aquí se cambia el efecto)
├── widgets/                   ← un archivo por widget (Jetpack Glance)
├── data/                      ← ajustes, clima, batería y calendario
├── ui/                        ← pantalla de ajustes (Jetpack Compose)
├── work/RefreshWorker.kt      ← actualización periódica
└── WidgetSync.kt              ← avisa a los widgets cuando algo cambia
```

¿Quieres un widget nuevo? Copia uno de `widgets/`, regístralo en `AndroidManifest.xml`, crea su archivo en `res/xml/` y añádelo a `WidgetSync.updateNow`.

## Ideas para próximas versiones

- Ubicación automática para el clima
- Estilo distinto para cada widget
- Pronóstico de varios días
- Widget de música / reproducción actual

## Licencia

[MIT](LICENSE): úsalo, modifícalo y compártelo libremente.
