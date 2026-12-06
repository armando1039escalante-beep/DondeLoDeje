# Publicar "¿Dónde lo dejé?" en Google Play

Guía paso a paso. Todo lo técnico ya está listo en este repositorio.

## 0. Una sola vez: activar la firma para Google Play

1. En GitHub abre el repositorio → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**.
2. **Name:** `KEYSTORE_PASSWORD`
3. **Secret:** la contraseña de tu clave de subida (está en el archivo `CLAVE-DE-FIRMA-GUARDAR.txt` que te entregó Claude).
4. Guarda. Después ve a **Actions** → **Build APK and AAB** → **Run workflow**.
5. En **Releases → latest** aparecerán `DondeLoDeje.aab` (para Google Play) y `DondeLoDeje.apk` (para tu celular). Las notas dirán "Firmado para Google Play: yes".

> Guarda el archivo `upload-keystore.jks` y su contraseña en un lugar seguro (por ejemplo, Google Drive y una USB). Si los pierdes, Google Play permite solicitar una nueva clave de subida, pero tarda unos días.

## 1. Cuenta de desarrollador
- https://play.google.com/console → cuenta **Personal** → pago único de US$25 → verificación de identidad.

## 2. Crear la app
- **Crear app** → Nombre: `¿Dónde lo dejé?` → Idioma predeterminado: Español (Latinoamérica) → **App** → **Gratis**.
  (Una app gratis puede vender "Pro" dentro de la app. Ojo: una vez publicada como gratis no se puede cambiar a de pago.)

## 3. Perfil de pagos (para cobrar Pro)
- Play Console → **Configuración** → **Perfil de pagos**: tus datos fiscales y cuenta bancaria. Esto lo llenas tú.

## 4. Subir la primera versión (prueba cerrada)
1. **Pruebas → Prueba cerrada → Crear pista** (o usa "Alpha").
2. **Crear versión** → sube `DondeLoDeje.aab`.
3. Acepta **Firma de apps de Google Play** (recomendado).
4. Agrega a tus probadores (mínimo **12** correos de Gmail) y comparte con ellos el enlace de inscripción.
5. Deben quedar inscritos **14 días seguidos**. Después pides **Acceso a producción**.

## 5. Crear el producto "Pro"
- **Monetizar → Productos → Productos integrados en la aplicación → Crear producto**
  - **ID del producto:** `pro_lifetime`  ← debe ser exactamente este
  - Nombre: `¿Dónde lo dejé? Pro` / Descripción: `Objetos ilimitados, respaldos y colores. Un solo pago.`
  - Precio sugerido: **US$2.99** (Google convierte a cada país).
  - **Activar**.
- (Esta opción aparece después de subir el primer .aab, porque la app incluye la biblioteca de facturación).

## 6. Contenido de la app (Política)
| Sección | Respuesta |
|---|---|
| Política de privacidad | El enlace público de tu política (ver abajo) |
| Anuncios | **No**, la app no contiene anuncios |
| Acceso a la app | Todas las funciones están disponibles sin restricciones (sin inicio de sesión) |
| Clasificación de contenido | Categoría **Utilidad / Productividad**; responde "No" a violencia, sexo, apuestas, etc. |
| Público objetivo | **18+** (o 13+). No dirigida a niños |
| Seguridad de los datos | ¿Recopila o comparte datos? **No**. (Todo se guarda en el dispositivo; Google Play maneja los pagos) |
| App de noticias / salud / gobierno | No |
| Identificador de publicidad | **No** usa ID de publicidad |

**Política de privacidad:** el archivo `docs/privacy.html` de este repositorio. Para tener un enlace público: abre la página de la política que te dio Claude → **Compartir** → **Publicar en la web**, y copia ese enlace. (O súbela gratis a cualquier hosting, por ejemplo Google Sites.)

## 7. Ficha de Play Store

**Categoría:** Productividad · **Etiquetas:** organización, productividad, hogar

### Español (Latinoamérica)
**Nombre (máx. 30):**
`¿Dónde lo dejé? Tus cosas`

**Descripción breve (máx. 80):**
`Guarda dónde dejas tus cosas con tu voz o una foto. Pregunta y te lo dice.`

**Descripción completa:**
```
¿Otra vez buscando el pasaporte, las llaves de repuesto o el cargador? Con ¿Dónde lo dejé? nunca más.

🎤 GUÁRDALO CON TU VOZ
Di "Dejé las llaves del coche en el cajón de la cocina" y la app anota el objeto, el lugar y hasta la categoría.

🔎 PREGUNTA Y TE RESPONDE
Di "¿Dónde está mi pasaporte?" y la app te muestra el lugar exacto, con foto, y te lo dice en voz alta. Encuentra aunque escribas con errores o sin acentos.

📸 CON FOTO
Toma una foto del objeto o del lugar donde lo guardaste para recordarlo al instante.

📍 TODO ORGANIZADO
• Lugares: ve qué guardaste en cada caja, cajón o repisa.
• "Lo moví": actualiza el lugar y conserva el historial.
• Importantes ⭐: documentos y llaves siempre a la vista.
• Prestado a…: recuerda a quién le prestaste qué.

🔒 100% PRIVADA
Sin cuentas, sin anuncios y sin internet. Todo se queda en tu teléfono.

🌎 Español e inglés · Tema claro y oscuro

⭐ PRO (un solo pago, tuyo para siempre)
• Objetos ilimitados (la versión gratis incluye 30)
• Respaldos: exporta e importa tus datos
• Colores para personalizar la app
```

### English (en-US)
**Name:** `Where Did I Put It? Find Stuff`

**Short description:**
`Save where you put things with your voice or a photo. Ask and it tells you.`

**Full description:**
```
Looking for your passport, spare keys or charger again? With Where Did I Put It? — never again.

🎤 SAVE IT WITH YOUR VOICE
Say "I put the car keys in the kitchen drawer" and the app records the item, the place and even the category.

🔎 ASK AND IT ANSWERS
Say "Where is my passport?" and the app shows you the exact spot, with a photo, and tells you out loud. It finds things even with typos.

📸 WITH PHOTOS
Snap the item or the place where you stored it to remember it instantly.

📍 ORGANIZED
• Places: see what you stored in every box, drawer or shelf.
• "I moved it": update the place and keep the history.
• Important ⭐: documents and keys always at hand.
• Lent to…: remember who borrowed what.

🔒 100% PRIVATE
No accounts, no ads, no internet. Everything stays on your phone.

🌎 Spanish and English · Light and dark theme

⭐ PRO (one payment, yours forever)
• Unlimited items (the free version includes 30)
• Backups: export and import your data
• Colors to personalize the app
```

## 8. Gráficos (en la carpeta `store-assets/`)
| Recurso | Archivo | Tamaño |
|---|---|---|
| Ícono | `store-assets/icon_512.png` | 512×512 |
| Gráfico destacado | `store-assets/es/feature_graphic_1024x500.png` (y `en/`) | 1024×500 |
| Capturas del teléfono | `store-assets/es/1_home.png` … `7_dark.png` (y `en/`) | 1080×2160 |

## 9. Lanzamiento
Cuando Google apruebe el acceso a producción: **Producción → Crear versión** → el mismo `.aab` (o uno nuevo) → **Enviar a revisión**. La revisión suele tardar de unas horas a unos días.

## Actualizaciones futuras
Cada cambio que Claude suba a GitHub genera un nuevo `.aab`. Antes de subirlo a Play, el `versionCode` en `app/build.gradle.kts` debe ser mayor que el anterior.
