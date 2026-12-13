# Cristal Widgets ✨

Widgets transparentes con estilo iOS y cristal líquido para Android. Cada widget se dibuja con el mismo cuidado que en iOS: tipografía, iconos multicolor, márgenes y tamaños pequeño, mediano y grande.

| Widget | Qué muestra | Al tocarlo |
|---|---|---|
| 🕒 **Reloj** | Digital con tu fuente, color o cristal líquido, altura de los números ajustable y fondo transparente; o analógico con esfera de cristal, clara u oscura | Abre tus alarmas |
| 🌤️ **Clima** | Ciudad, temperatura, estado, máx./mín., pronóstico por horas (mediano) y por días (grande), fondo de cielo opcional | Lo actualiza |
| 🔋 **Batería** | Anillo de carga como en iOS, porcentaje, rayo al cargar, amarillo en ahorro de energía | Lo actualiza |
| 📅 **Calendario** | Día en grande, próximos eventos y el mes completo (grande) | Abre el calendario |
| 📝 **Notas** | Lista tipo Recordatorios desplazable, con color de encabezado a tu gusto | Círculo = marcar · texto = editar · ✕ = borrar · ＋ = escribir (en una ventanita, sin abrir la app) |

**Personalización por widget:** 20 familias de fuentes (moderna tipo iOS, redondas, serif, y retro/cuadradas: Tecno, Píxel, Arcade, Futuro, Industrial, Terminal, Art déco…), grosor, tamaño del texto, color libre o **texto de cristal** (translúcido con brillo), y color de acento.

**Cristal (para todos):** opacidad, reflejo, borde brillante, esquinas, color y estilos rápidos (Cristal, Claro, Escarcha, Ahumado, Invisible).

La app muestra una vista previa exacta de cada widget sobre un fondo de prueba (puedes usar una foto tuya) y tiene un botón para añadirlo directamente a la pantalla de inicio.

## Descargar e instalar

1. Ve a la sección **[Releases](../../releases)** de este repositorio.
2. Descarga el archivo `CristalWidgets-vX.Y.Z.apk` desde tu teléfono.
3. Ábrelo. Android te pedirá permiso para instalar apps de fuentes desconocidas: concédelo al navegador o al gestor de archivos.
4. Abre **Cristal Widgets**, ajusta el estilo y luego añade los widgets: mantén presionado un espacio vacío de la pantalla de inicio → **Widgets** → **Cristal Widgets**.

Requiere Android 8.0 o superior. El segundero del reloj analógico necesita Android 12.

El reloj digital se redibuja al empezar cada minuto para poder usar tu fuente. Si tu teléfono no permite alarmas exactas, la app te lleva al ajuste **Alarmas y recordatorios**; mientras tanto el reloj usa la fuente del sistema.

## Sobre el efecto de cristal

Android no permite que un widget desenfoque el fondo de pantalla que tiene detrás (a diferencia de iOS). Por eso el efecto se construye por capas: un cuerpo translúcido, un reflejo diagonal, una luz superior, una sombra interior y un borde que brilla en las esquinas. Con un fondo de pantalla colorido se ve muy bien. Si prefieres que sólo floten las letras, elige **Fondo: Transparente** en cada widget: el texto queda en cristal líquido o del color que elijas.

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

## Fuentes

Todas las fuentes son libres (SIL Open Font License 1.1) y van recortadas a caracteres latinos para que la app pese poco. Sus licencias están en `app/src/main/assets/licenses/` y en **Acerca de** dentro de la app. Lora y Anonymous Pro se renombraron a "Cristal Serif" y "Cristal Mono" porque su licencia lo pide para versiones modificadas.

Para añadir una fuente: ponla en `tools/fonts.py`, ejecuta `python3 tools/fonts.py app/src/main/res/font` y luego `python3 tools/gen.py` (crea el layout del reloj y el catálogo).

## Estructura del código

```
app/src/main/java/com/cristal/widgets/
├── glass/GlassRenderer.kt     ← dibuja el cristal (aquí se cambia el efecto)
├── render/                    ← dibuja cada widget (texto de cristal, iconos, diseños iOS)
├── widgets/Widgets.kt         ← los 5 widgets (Jetpack Glance)
├── data/                      ← ajustes, fuentes, clima, batería y calendario
├── ui/                        ← la app estilo iOS (Jetpack Compose)
├── work/RefreshWorker.kt      ← actualización periódica
└── WidgetSync.kt              ← avisa a los widgets cuando algo cambia
```

¿Quieres un widget nuevo? Crea su dibujo en `render/`, su clase en `widgets/Widgets.kt`, regístralo en `AndroidManifest.xml` y `res/xml/`, y añádelo a `WidgetKind` y a `WidgetSync.updateNow`.

## Ideas para próximas versiones

- Ubicación automática para el clima
- Varias copias del mismo widget con estilos distintos
- Widget de música / reproducción actual

## Licencia

[MIT](LICENSE): úsalo, modifícalo y compártelo libremente.
