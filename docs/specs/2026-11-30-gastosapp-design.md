# GastosApp — diseño (BORRADOR, pendiente de aprobación)

Fecha: 2026-11-30. Estado: borrador para que Marcos lo apruebe antes de escribir código.

## Intención
Hoy los gastos se recogen a mano y Claude tiene que preguntar cada vez qué se gastó.
Se quiere que el celular Android registre solo los movimientos y que el PC reciba los datos
para `Cuentas-2026.xlsx` y `PLAN-TARJETAS.md`.

## Metas
- Captura automática desde las **notificaciones del celular** (Bancolombia primero; luego Nequi y Nu).
- Captura manual rápida desde la **barra de notificaciones** (tile de Ajustes rápidos) para efectivo.
- **Todo el control desde el celular**: revisar, corregir, categorizar.
- **Enviar al PC** sin pasos manuales: los dos PCs (escritorio y portátil) ven los datos.
- **Correo como respaldo**: si una notificación no se detecta, el gasto se recupera del correo del banco.
- Control de versiones en git, repo privado.

## No metas
- No pagar, transferir ni tocar cuentas: solo leer avisos.
- No publicar la app en tiendas.
- No análisis de inversiones.

## Anti-metas (sería un fracaso aunque funcione)
- Que el mismo gasto quede anotado dos veces (notificación + correo + SMS).
- Que datos financieros salgan a servidores de terceros.
- Que haya que pagar o “crackear” PennyWise Pro: lo que falte se escribe como función propia.

## Enfoques considerados
| Enfoque | Ventaja | Costo | Decisión |
|---|---|---|---|
| A. Fork de PennyWise (Kotlin, AGPL-3.0) | Ya lee Bancolombia (SMS), tile de Ajustes rápidos, widgets, datos solo en el celular, desarrollo activo | El envío al PC y el correo se escriben aparte; algunas funciones son Pro | **Elegido por Marcos (2026-11-30)** por practicidad diaria |
| B. Fork de Cashew (Flutter, GPL-3.0) | Web en el PC y sync; ya importa desde Gmail | Sin reglas de Bancolombia; sync por Firebase (nube); menos activo | Descartado |
| C. Desde cero (Kotlin) | Control total | Mucho más trabajo | Descartado |

## Diseño
1. **App Android (fork de PennyWise)**
   - Activar/ampliar la lectura de notificaciones para las apps Bancolombia, Nequi y Nu
     (además del SMS que ya soporta). Parsers nuevos en `parser-core`, con pruebas usando
     textos de ejemplo **anonimizados**.
   - Mantener el tile de Ajustes rápidos para gastos en efectivo.
   - **Función propia “Enviar al PC”**: exporta los movimientos nuevos a un archivo (CSV/JSON)
     en una carpeta sincronizada, a diario y con un botón. No usa la exportación Pro ni el webhook Pro.
2. **Puente al PC**: carpeta sincronizada (ver “Pendiente de decidir”).
3. **Script del PC (Python)**: lee el archivo, quita duplicados (fecha + valor + cuenta + comercio)
   y actualiza `Cuentas-2026.xlsx`; añade un resumen al Historial de `PLAN-TARJETAS.md`.
   Reutiliza `Finanzas\scripts-cuentas` (`parse.py`, `build.py`).
4. **Respaldo por correo (Python, PC)**: Gmail en **solo lectura** (OAuth, sin contraseñas guardadas),
   parsers por banco; solo agrega lo que la app no registró.

## Restricciones
- Celular: Android (Galaxy S26 Ultra, Android 16).
- Desarrollo en el **portátil** (tiene Android Studio / entorno). El escritorio solo consume los datos.
- Licencia AGPL-3.0 heredada: repo privado; si algún día se publica, publicar el código.
- Sin datos financieros reales en el repo; los ejemplos de prueba van anonimizados.

## Pendiente de decidir (Marcos)
- Carpeta del puente: OneDrive o Google Drive. Ojo: la bitácora tiene una regla previa
  (“finanzas solo por Drive, nunca por OneDrive”) y hoy se pidió moverlas a OneDrive.
- Repo remoto: crear el privado en GitHub desde el portátil.

## A cargo del constructor
- Detalles de parsers, formato exacto del archivo de exportación, categorías iniciales
  (tomarlas de la hoja “Comercios” del Excel), estructura del script del PC.
