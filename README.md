# ¿Dónde lo dejé? · Where Did I Put It?

App para Android que recuerda dónde guardas tus cosas. Dile **"Dejé las llaves en el cajón de la cocina"** y después pregúntale **"¿Dónde están las llaves?"**: te responde en pantalla y en voz alta.

*Android app that remembers where you put your things. Works in Spanish and English.*

## Funciones

- **Un solo botón de voz**: entiende si estás *guardando* algo o *buscando* algo, en español o inglés.
- **Fotos** de cada objeto (cámara o galería), con rotación automática y compresión.
- **Búsqueda inteligente**: tolera faltas de ortografía, plurales y acentos; busca en nombre, lugar, categoría, notas y en la persona a quien se lo prestaste.
- **Respuestas en voz alta** (texto a voz del sistema).
- **"Lo moví"**: actualiza el lugar y guarda el historial de ubicaciones anteriores.
- **Lugares**: todos tus objetos agrupados por sitio.
- **Importantes ⭐** y **Prestado a…**
- **Respaldo**: exportar e importar un archivo `.json`.
- **Español / Inglés** automático o manual, **tema claro / oscuro**.
- **100 % privado**: sin cuentas, sin internet, sin anuncios y **sin permisos peligrosos**.

## Versión Pro y Google Play

- Gratis: hasta 30 objetos. **Pro** (pago único con Google Play, producto `pro_lifetime`): objetos ilimitados, respaldos y colores.
- Guía completa para publicar, textos de la ficha y respuestas de Play Console: [`docs/PLAY_STORE.md`](docs/PLAY_STORE.md).
- Política de privacidad: [`docs/privacy.html`](docs/privacy.html). Gráficos para la tienda: [`store-assets/`](store-assets/).
- Cada cambio genera en **Releases → latest** el `.apk` (para tu celular) y el `.aab` (para Google Play).

## Cómo obtener el APK

### Opción A: Android Studio (en tu computadora)
1. Instala [Android Studio](https://developer.android.com/studio).
2. *File → Open…* y elige la carpeta `DondeLoDeje`.
3. Espera a que termine "Gradle Sync" (descarga lo necesario la primera vez).
4. *Build → Build App Bundle(s) / APK(s) → Build APK(s)*.
5. El APK queda en `app/build/outputs/apk/debug/app-debug.apk`. Pásalo a tu celular e instálalo
   (Android te pedirá permitir "instalar apps de origen desconocido").

### Opción B: GitHub (sin instalar nada)
1. Crea un repositorio en GitHub y sube esta carpeta.
2. GitHub Actions compila solo (archivo `.github/workflows/build-apk.yml`).
3. En la pestaña **Actions**, abre la última ejecución y descarga **DondeLoDeje-APK**.

## Estructura

```
app/src/main/
  assets/www/index.html   Interfaz completa (HTML/CSS/JS, ES/EN, IndexedDB)
  java/.../MainActivity.kt  Contenedor nativo: voz, cámara, TTS, respaldos, compartir
  res/                    Íconos, temas claro/oscuro, nombre de la app ES/EN
```

- `minSdk 24` (Android 7.0+), `targetSdk 36` (Android 16, requisito actual de Google Play).
- El APK de *release* está firmado con la clave de depuración para instalarlo directamente; para publicarlo en Google Play, usa tu propia clave.
