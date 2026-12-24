# LosandWin

<img src="docs/brand/losandwin-logo-512.png" alt="Logo de LosandWin" width="96" align="right">

**LosandWin** es una variante personal de **[PennyWise](https://github.com/sarim2000/pennywiseai-tracker)**,
el registro de gastos para Android que lee los SMS del banco dentro del celular. Tus datos solo
salen de él si tú activas *Enviar al PC* o *Enviar a la web*.

> **Esta app no es mía de origen.** Todo el trabajo de fondo (la lectura de SMS de más de
> 170 bancos, la interfaz, la IA en el dispositivo, las copias de seguridad, los widgets)
> es de **[Sarim Ahmed (sarim2000)](https://github.com/sarim2000)** y de quienes contribuyen a
> PennyWise. LosandWin solo agrega lo que necesitaba para usarla en Colombia.
> Si te sirve, **usa y apoya la app original**: [github.com/sarim2000/pennywiseai-tracker](https://github.com/sarim2000/pennywiseai-tracker).

## Mascotas oficiales: el caballero y el ángel

Dibujadas para LosandWin. El **caballero** (un yelmo con visera) viene por defecto en el botón
de la IA y en el chat. En *Ajustes → Mascota* puedes cambiarlo por el **ángel** con aureola,
o por un gato, un lobo, un hámster o un perro salchicha.

## Instalar en el celular

Android 8 o posterior.

1. En el celular, abre la [última versión](https://github.com/C4t-eyex/LosandWin/releases/latest)
   y descarga el archivo `LosandWin-….apk`.
2. Ábrelo y permite *Instalar aplicaciones desconocidas* para el navegador.
3. Al abrir la app, da permiso de **SMS** y de **notificaciones**. Para leer las apps del banco,
   activa también el *acceso a notificaciones*. Si Android dice que es un *ajuste restringido*:
   *Ajustes del celular → Aplicaciones → LosandWin → ⋮ → Permitir ajustes restringidos*.
4. Para que no deje de leer movimientos, quita la restricción de batería de LosandWin.
5. Para el chat, descarga el modelo desde la pantalla del chat (cerca de 1,5 GB, usa Wi-Fi).
6. Revisa tus cuentas y tarjetas en *Cuentas*: pon el saldo, el cupo y la fecha de corte.

Cada celular guarda sus propios datos; no se comparte nada entre personas. El PennyWise
oficial puede estar instalado al mismo tiempo. Para pasar tus datos a otro celular usa la
copia de seguridad de la app.

## Por qué existe esta variante

Quería llevar mis gastos en Colombia desde el celular y tener los movimientos también en
una hoja de cálculo del PC. PennyWise ya hacía casi todo, así que la uso como base y le
agrego lo que faltaba para ese uso personal:

| Qué agrega | Detalle |
|---|---|
| Bancos colombianos | Lector de SMS de **Bancolombia** actualizado (remitente 85784, montos en `COP45.900,00` y `$55,000.00`, tarjeta de crédito, compras en USD) y lectores nuevos para **Nequi**, **Nu** y **Ualá**. También lee las notificaciones de las apps de Bancolombia, Nequi, Nu y Ualá (dinero recibido y, en Nu, las compras), sin duplicar lo que ya entró por SMS. Las compras pagadas con Ualá o Nequi descuentan el saldo de la cuenta. |
| Compras con Nu y Google Wallet | El aviso de Google Wallet de una compra con la tarjeta Nu se registra, y junto con el aviso de Nu cuenta como una sola compra. |
| Compras repetidas | Dos SMS de compra idénticos (mismo valor y comercio) se registran como dos compras. |
| Español completo | Los ~1.070 textos que faltaban, en español neutro con términos de Colombia (cupo, extracto, CDT). |
| Leer correo (Gmail) | En *Ajustes → Datos*: revisa cada 3 horas las alertas de Bancolombia que llegan al correo y registra solo lo que no entró por SMS (sin duplicar). La contraseña de aplicación se guarda cifrada en el celular. |
| Saldos de Bancolombia | Los avisos "a tu cuenta AHORROS" que no traen número mueven el saldo de la única cuenta de ahorros del banco, y un pago hecho el día del corte paga la factura de ese corte. |
| Pagos a tarjeta como gasto | En *Gastado este mes*, un pago a una tarjeta de crédito cuenta como gasto (la plata ya no se puede usar) y además baja la deuda de la tarjeta. Si activas que las compras con tarjeta cuenten como gasto, el pago no se suma para no contarlo doble. |
| Logos de bancos | Nequi, Ualá, Nu y ARQ (DolarApp) muestran su logo, como Bancolombia. |
| Enviar al PC (experimental) | Solo aparece con el *Modo desarrollador* activado. En *Ajustes → Gestión de datos → Enviar al PC*: guarda todos los movimientos en un JSON dentro de una carpeta que tú eliges (por ejemplo, Google Drive), una vez al día o con el botón *Enviar ahora*. El envío diario no reescribe el archivo si nada cambió y espera si la batería está baja. No incluye el texto de los SMS. |
| Enviar a la web (experimental) | En la misma sección: manda el mismo JSON por HTTPS a tu propia instalación de LosandWin Web, con una clave que solo sirve para importar. La dirección puede fijarse o buscarse sola (el servidor la publica firmada en ntfy.sh). Si el envío diario falla se reintenta; *Enviar ahora* muestra el fallo. Para revisar un envío: `adb logcat -s LwEnvio` (sin clave ni movimientos). |
| Sello de conexión y datos de uso | El perfil muestra un candado (datos en tu celular) o *Conectado a la web* en azul; al tocarlo puedes desconectar. *Compartir datos de uso* viene apagado: si lo aceptas, envía a tu servidor solo comercio, categoría, banco y veces de tus compras (sin montos, fechas, cuentas, SMS, envíos ni ingresos), te muestra la lista antes y al apagarlo se borra. |
| Abonar a la tarjeta | En *Cuentas*, toca la tarjeta y *Abonar*: escribes el monto y la cuenta de origen, y la deuda baja. Se guarda como transferencia, así que no se cuenta dos veces. |
| Transferencia que sí fue gasto | En el detalle de una transferencia a una cuenta tuya, *Sí lo gasté* la anota además como gasto (por ejemplo, el parqueadero pagado con Nequi). |
| Preguntas en el chat | Responde con tus datos cuánto gastaste o recibiste (hoy, ayer, este mes, por categoría o comercio), comparaciones entre meses, saldos, tarjetas, préstamos, metas, presupuestos y suscripciones. Las demás preguntas las responde el modelo del celular, que puede equivocarse. |
| Menos batería | Los widgets se actualizan solos cada 3 horas (y al instante cuando entra un movimiento), en vez de cada 30 minutos. |
| Nombre e icono | Se llama LosandWin y tiene icono propio (una línea que baja y sube formando una W). |
| IA que entiende español | Al anotar gastos por chat, la IA entiende montos como `15.000`, `15 mil`, `20 lucas` o `2 millones`; toma `$` y "pesos" como COP; reconoce gasté, pagué, recibí, me consignaron, factura, arriendo o quincena (con o sin tilde); no anota como pagado lo que es un plan ("voy a", "mañana", preguntas), y separa varios movimientos unidos con "y". |
| Mascota | El búho del original se reemplaza por el caballero, o por la que elijas. |
| Logos de comercios | Comercios frecuentes en Colombia con su logo y la categoría en pequeño. |
| Alertas sin duplicar | El mismo cargo de Bancolombia por SMS y por correo cuenta una sola vez. |
| Sin sección de Ayuda | Se quitaron de Ajustes los enlaces a los canales de PennyWise (FAQ, guía, reportes, Discord y calificar en Play), que no aplican a esta variante. |
| Sin avisos de propina | En la variante F-Droid, que ya trae todas las funciones Pro desbloqueadas como en el original, se quitaron los avisos de "apoya el desarrollo". El apoyo al autor sigue estando aquí arriba. |

Esta variante está al día con **PennyWise 2.29.0** (con los cambios posteriores hasta diciembre de 2026). La oficial y la de pruebas se compilan siempre
sobre la edición con todo desbloqueado: LosandWin no cobra ni invita a pagar.

Todo lo demás es PennyWise tal cual. El README original está en
[`docs/README-PennyWise.md`](docs/README-PennyWise.md).

## Compilar

Necesitas un JDK 21 (el script lo busca solo).

```bash
./init.sh parser                    # pruebas de los lectores de SMS
./gradlew :app:assembleFdroidDebug  # APK con todo desbloqueado
```

El APK queda en `app/build/outputs/apk/fdroid/debug/`. Es la versión de pruebas: se instala aparte
y su icono es gris. Para una versión de entrega,
`./gradlew :app:assembleFdroidRelease` y firma el APK con tu propia llave (`apksigner sign`).

## Traer cambios del original

```bash
git remote add upstream https://github.com/sarim2000/pennywiseai-tracker.git
git fetch upstream && git merge upstream/main
```

Al resolver choques, conservar los cambios de LosandWin (Enviar al PC, Bancolombia, español),
traducir al español los textos nuevos y correr `./init.sh` antes de unir.

## Privacidad

- La app procesa los SMS **solo en el celular**, igual que PennyWise.
- *Enviar al PC* y *Enviar a la web* están apagados hasta que los configures; envían tus
  movimientos (sin el texto de los SMS) a la carpeta o al servidor que elijas.
- Este repositorio no contiene datos financieros reales. Los ejemplos de SMS de las pruebas
  son sintéticos.

## Licencia y créditos

- Código original: **PennyWise** © Sarim Ahmed y contribuidores, bajo
  [GNU AGPL-3.0](LICENSE).
- LosandWin es una obra derivada y se publica bajo la misma licencia AGPL-3.0, con su
  código fuente completo en este repositorio.
- "PennyWise" es el nombre del proyecto original. LosandWin no es una versión oficial ni
  está respaldada por su autor.
- Los nombres y logos de bancos y comercios son marcas de sus dueños. Se usan solo para
  identificar los movimientos; LosandWin no está afiliada ni respaldada por ellos.
