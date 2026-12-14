# LosandWin

<img src="docs/brand/losandwin-logo-512.png" alt="Logo de LosandWin" width="96" align="right">

**LosandWin** es una variante personal de **[PennyWise](https://github.com/sarim2000/pennywiseai-tracker)**,
el registro de gastos para Android que lee los SMS del banco dentro del celular, sin enviar
tus datos a ningún servidor.

> **Esta app no es mía de origen.** Todo el trabajo de fondo —la lectura de SMS de más de
> 170 bancos, la interfaz, la IA en el dispositivo, las copias de seguridad, los widgets—
> es de **[Sarim Ahmed (sarim2000)](https://github.com/sarim2000)** y de quienes contribuyen a
> PennyWise. LosandWin solo agrega lo que necesitaba para usarla en Colombia.
> Si te sirve, **usa y apoya la app original**: [github.com/sarim2000/pennywiseai-tracker](https://github.com/sarim2000/pennywiseai-tracker).

## Por qué existe esta variante

Quería llevar mis gastos en Colombia desde el celular y tener los movimientos también en
una hoja de cálculo del PC. PennyWise ya hacía casi todo, así que la uso como base y le
agrego lo que faltaba para ese uso personal:

| Qué agrega | Detalle |
|---|---|
| Bancos colombianos | Lector de SMS de **Bancolombia** actualizado (remitente 85784, montos en `COP45.900,00` y `$55,000.00`, tarjeta de crédito, compras en USD) y lectores nuevos para **Nequi**, **Nu** y **Ualá**. También lee las notificaciones de las apps de Bancolombia, Nequi, Nu y Ualá (por ahora, el dinero recibido), sin duplicar lo que ya entró por SMS. |
| Español completo | Los ~1.070 textos que faltaban, en español neutro con términos de Colombia (cupo, extracto, CDT). |
| Leer correo (Gmail) | En *Ajustes → Datos*: revisa cada 3 horas las alertas de Bancolombia que llegan al correo y registra solo lo que no entró por SMS (sin duplicar). La contraseña de aplicación se guarda cifrada en el celular. |
| Saldos de Bancolombia | Los avisos "a tu cuenta AHORROS" que no traen número mueven el saldo de la única cuenta de ahorros del banco, y un pago hecho el día del corte paga la factura de ese corte. |
| Pagos a tarjeta como gasto | En *Gastado este mes*, un pago a una tarjeta de crédito cuenta como gasto (la plata ya no se puede usar) y además baja la deuda de la tarjeta. Si activas que las compras con tarjeta cuenten como gasto, el pago no se suma para no contarlo doble. |
| Logos de bancos | Nequi, Ualá, Nu y ARQ (DolarApp) muestran su logo, como Bancolombia. |
| Enviar al PC | En *Ajustes → Gestión de datos → Enviar al PC*: guarda todos los movimientos en un JSON dentro de una carpeta que tú eliges (por ejemplo, Google Drive), una vez al día o con el botón *Enviar ahora*. El envío diario no reescribe el archivo si nada cambió y espera si la batería está baja. No incluye el texto de los SMS. |
| Menos batería | Los widgets se actualizan solos cada 3 horas (y al instante cuando entra un movimiento), en vez de cada 30 minutos. |
| Nombre e icono | Se llama LosandWin y tiene icono propio (una línea que baja y sube formando una W). |
| IA que entiende español | Al anotar gastos por chat, la IA entiende montos como `15.000`, `15 mil`, `20 lucas` o `2 millones`; toma `$` y "pesos" como COP; reconoce gasté, pagué, recibí, me consignaron, factura, arriendo o quincena (con o sin tilde); no anota como pagado lo que es un plan ("voy a", "mañana", preguntas), y separa varios movimientos unidos con "y". |
| Mascota a elegir | El búho del botón de la IA se cambia en *Ajustes → Mascota* por un gato, un lobo, un hámster o un perro salchicha. |
| Sin sección de Ayuda | Se quitaron de Ajustes los enlaces a los canales de PennyWise (FAQ, guía, reportes, Discord y calificar en Play), que no aplican a esta variante. |
| Sin avisos de propina | En la variante F-Droid, que ya trae todas las funciones Pro desbloqueadas como en el original, se quitaron los avisos de "apoya el desarrollo". El apoyo al autor sigue estando aquí arriba. |

Todo lo demás es PennyWise tal cual. El README original está en
[`docs/README-PennyWise.md`](docs/README-PennyWise.md).

## Compilar

Necesitas un JDK 21 (el script lo busca solo).

```bash
./init.sh parser                    # pruebas de los lectores de SMS
./gradlew :app:assembleFdroidDebug  # APK con todo desbloqueado
```

El APK queda en `app/build/outputs/apk/fdroid/debug/`.

## Traer cambios del original

```bash
git remote add upstream https://github.com/sarim2000/pennywiseai-tracker.git
git fetch upstream && git merge upstream/main
```

Al resolver choques, conservar los cambios de LosandWin (Enviar al PC, Bancolombia, español),
traducir al español los textos nuevos y correr `./init.sh` antes de unir.

## Privacidad

- La app procesa los SMS **solo en el celular**, igual que PennyWise.
- Este repositorio no contiene datos financieros reales. Los ejemplos de SMS de las pruebas
  son sintéticos.

## Licencia y créditos

- Código original: **PennyWise** © Sarim Ahmed y contribuidores, bajo
  [GNU AGPL-3.0](LICENSE).
- LosandWin es una obra derivada y se publica bajo la misma licencia AGPL-3.0, con su
  código fuente completo en este repositorio.
- "PennyWise" es el nombre del proyecto original. LosandWin no es una versión oficial ni
  está respaldada por su autor.
