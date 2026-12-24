# Changelog

## [Sin publicar]

## [1.7.0] — 2026-12-24

### Slots sin nombre

- El nombre es opcional: el texto que guardás sin nombre queda sin título y la card muestra más líneas. Links, colores, imágenes y archivos toman uno automático. Para quitar un nombre, borralo (clic derecho › Renombrar…).

### Cuenta y suscripción

- Slots ahora pide iniciar sesión y ofrece **30 días de prueba gratis**. Después, suscripción anual de USD 9,99 desde el botón «Suscribirme» (en Ajustes › Cuenta o en la tarjeta de bloqueo). Una suscripción vale en todos tus dispositivos (hasta 3).
- Si se termina la prueba o la suscripción, la app se bloquea, pero **nunca se borran tus slots ni tu historial**: al suscribirte vuelve todo.
- La licencia se verifica con una respuesta firmada por el servidor: no se puede saltear editando archivos ni atrasando el reloj de la Mac.
- Sin conexión, la app sigue funcionando hasta 14 días desde la última verificación.
- Acceso gratis por invitación para quienes colaboran con Slots.

## [1.6.0] — 2026-12-17

### Tema oscuro

- Slots ahora tiene tema claro y oscuro. Por defecto sigue al sistema (Automático) y se cambia en Ajustes › General › Apariencia (Automático, Claro u Oscuro). El cambio se hace con una transición suave.
- El panel, la barra del notch, Ajustes, el tutorial y las ventanas de cuenta tienen su versión oscura. Los colores que elegís para tus slots (Tinta, Naranja, Arena, degradé) se ven igual en los dos temas.

### Ajustes

- La ventana de Ajustes ya no se cierra sola al hacer clic afuera o al tomar una captura. Tiene un botón ✕ arriba a la derecha (también Esc o ⌘W) y se puede mover arrastrando la parte de arriba.

### Panel y notch

- Si con el panel abierto te pasás a otra app (⌘Tab, Dock…), el panel se cierra y te quedás en esa app, en vez de devolverte a la anterior.
- En la barra del notch, un gesto del trackpad pasa una sola página; para seguir hay que volver a deslizar.

### Arreglos

- Al renombrar una biblioteca o editar un slot, las flechas ↑↓ se quedan en el campo de texto y ya no saltan a la lista del historial.
- Al copiar un slot con un clic (o cerrar el panel con Esc o la ✕), el foco vuelve al campo donde estabas, así podés pegar enseguida con ⌘V.

## [1.5.0] — 2026-12-02

### Licencia (preparada, todavía apagada)

- Cliente de licencia: prueba de 30 días desde la cuenta, suscripción anual, 3 dispositivos, tarjeta de bloqueo y login obligatorio. Queda desactivado hasta desplegar el backend (`functions/`).
- Se eliminó la licencia por clave del pago único; en Ajustes › Cuenta aparecen Suscripción y Dispositivos.

### Perfil

- En Ajustes › Cuenta podés cargar tu nombre y apellido (se guarda en tu cuenta) y elegir una foto (se guarda solo en tu Mac).

### Arreglos

- El aviso de actualización (hay versión nueva / ya estás al día) aparece siempre por delante del panel.
- Un puntito naranja en el ícono de la barra de menú indica que hay una actualización esperando.
- La búsqueda automática de actualizaciones queda fijada en una vez por día.
- En el tutorial, el paso del notch muestra cómo baja la barra con tus slots.

### Idioma

- La app está en español e inglés. Al primer arranque usa el idioma del sistema (inglés si no es español) y se puede cambiar en Ajustes › General › Idioma (Automático, Español o English).

## [1.4.1] — 2026-11-25

### Tutorial

- Explica que los atajos vienen de fábrica pero se pueden cambiar: el de cada slot (clic en el atajo de la card) y el que abre el panel (Ajustes › Atajos).
- Paso nuevo sobre la barra del notch: cómo se abre, qué muestra y que se puede ajustar o apagar. El recorrido pasa a tener 9 pasos.

## [1.4.0] — 2026-11-22

### Cuenta

- Se puede crear una cuenta de Slots con Google o con email y contraseña (Firebase Auth). Se ofrece una sola vez después del tutorial y es opcional: «Ahora no» la cierra y la app se usa igual. Iniciar sesión con Apple todavía no está en la versión descargable: Apple no permite ese permiso en apps fuera del App Store.
- Ajustes › Cuenta: ver con qué proveedor entraste, cerrar sesión y eliminar la cuenta (pide volver a identificarte). Eliminar la cuenta no borra los slots de la Mac.
- La cuenta guarda solo email, proveedor e identificador. No toca slots, historial ni licencia.
- Ver u ocultar la contraseña, restablecerla por mail, y efectos de hover y de clic como el resto de la app.

### Interfaz

- Las confirmaciones (cerrar sesión, eliminar cuenta, vaciar historial, restaurar atajos) usan la tarjeta de la app en vez del diálogo gris del sistema.
- Esc y el clic afuera hacen lo mismo en todas las tarjetas: volver o cancelar. En Ajustes, Esc vuelve al panel y un segundo Esc lo cierra (antes el panel no recibía el teclado al volver de Ajustes).
- Ajustes se cierra con un clic afuera aunque no sea la ventana activa.

## [1.3.2] — 2026-11-21

### Primer arranque

- Se eliminó el onboarding anterior: ahora todo es el tutorial nuevo. Después del recorrido, si hace falta, pide el permiso de Accesibilidad (para pegar en otras apps) y pregunta si querés compartir uso anónimo, con el mismo estilo.
- «Cómo usar Slots», en el menú del ícono y en Ajustes, abre el tutorial nuevo.

### Mantenimiento

- Limpieza de código sin uso (vistas, constantes y funciones que quedaron de versiones anteriores).

## [1.3.1] — 2026-11-20

### Notch

- El sombreado que rodea el notch mientras esperás que se abra la barra ahora se nota bastante más: halo naranja, sombra oscura y un borde nítido pegado al notch.

## [1.3.0] — 2026-11-18

### Ajustes

- Rediseño completo con el sistema de Dante: vidrio con valores fijos (no cambia con lo que haya detrás), tipografía Inter Tight, menú lateral, cards y filas, interruptores y botones nuevos.
- La ventana ya no tiene marco ni los botones de macOS: esquinas de radio 32, se mueve arrastrando el fondo y se cierra con Esc, ⌘W o un clic afuera. Esc o clic afuera vuelve al panel; otro Esc o clic afuera cierra el panel.
- Vaciar el historial ahora pide confirmación.

### Tutorial de primera vez

- Después del onboarding aparece una bienvenida y un recorrido de 8 pasos sobre un panel de ejemplo que no toca tus slots ni tu historial. Se puede volver a ver desde Ajustes › General › Ayuda.

### Notch

- La barra se abre después de dejar el mouse sobre el notch (0,3 s por defecto; en Ajustes › Barra del notch se elige Rápido, Normal o Lento). Arrastrar un archivo la sigue abriendo al instante.
- Mientras esperás que se abra, un sombreado cálido rodea el notch y va creciendo hasta que aparece la barra.
- La barra cuelga del borde superior de la pantalla: un cuello del ancho del notch sube hasta arriba y se abre en curva debajo de la barra de menú, así no tapa los menús de las apps.

### Panel

- Al copiar un slot con un clic: el título pasa a «Copiado», aparece un tilde y un resplandor naranja, y las otras cards se apagan (igual que en el iPhone). También en las cards del notch.
- Una sola barra de scroll fina, centrada entre los slots y el historial.
- Cambiar de biblioteca es más rápido y ya no se traba; el panel se abre más rápido.
- Las imágenes de slots e historial se guardan reducidas en memoria: ya no se decodifican en cada redibujado (menos trabas).
- «Copiado» se pinta primero y el portapapeles se escribe 30 ms después, así también se ve con imágenes pesadas.
- Al levantar una biblioteca para reordenarla ya no se estira.
- La sombra de las bibliotecas al pasar el mouse ya no se corta.

## [1.2.0] — 2026-11-16

### Más slots

- Cada biblioteca puede tener más de 5 slots. Los primeros 5 conservan el atajo según su posición; del 6 en adelante van debajo de una línea «Sin atajo» y la zona de slots tiene scroll.
- La card punteada «Nuevo slot» está siempre al final. Con un clic o con ⌘N crea un slot nuevo con el nombre en edición: Enter lo guarda, Esc lo descarta y ⌘V guarda ahí lo que tengas copiado.
- Arrastrar algo del historial, o un archivo, sobre «Nuevo slot» crea un slot con ese contenido. «Guardar portapapeles» usa el primer slot vacío y, si están todos ocupados, crea uno al final.
- Arrastrar un slot sobre otro los intercambia (contenido, nombre y fondo) y el resto queda igual; el slot arrastrado se asienta en su lugar desde donde lo soltaste y, después, el otro viaja al lugar libre; el notch avisa. Si uno llega a los 5 primeros, avisa con qué atajo quedó.
- Al arrastrar cerca del borde de la grilla, esta se desplaza sola.
- Los slots del 6 en adelante pueden tener atajos propios: sin atajo de fábrica, se asignan desde «+ Atajo» en la card.
- Los slots vacíos del 6 en adelante se pueden eliminar (tacho en la card o menú «Eliminar slot») y los siguientes suben un lugar; si tienen contenido, la cruz los vacía primero.
- Un slot nuevo, o uno que recibe contenido, entra con un pequeño «pop» y un halo cálido, igual en el panel y en el notch.

### Notch

- La barra es más baja: las cards son apaisadas y muestran menos información (sin el texto de tipo y tamaño). Al pasar el mouse aparece la cruz para vaciar un slot, o el tacho en los slots vacíos del 6 en adelante.
- Con más de 5 slots, pasa de página con la rueda, el trackpad o las flechas ▲▼ de la derecha; la fila se desliza en vertical, como el scroll del panel.
- Al final de la lista hay un tile «Nuevo slot»: un clic guarda el portapapeles en un slot nuevo sin cerrar la barra.
- Las bibliotecas se pueden crear (+), renombrar, mover, reordenar arrastrando y eliminar arrastrando al tacho o con clic derecho, como en el panel.
- Los nombres largos de biblioteca se acortan y, con muchas, la fila se desplaza hasta la activa sin pisar los botones (también en el panel).

### Ajustes

- La ventana tiene vidrio hasta arriba y un borde fino, y los botones de cerrar y minimizar responden.

## [1.1.0] — 2026-11-11

### iCloud

- Las bibliotecas y los slots se sincronizan entre tus dispositivos por tu cuenta de iCloud, con tu base privada. El historial no se sincroniza.
- Un slot con un archivo guardado en otro dispositivo se ve con su nombre y «Solo en otro dispositivo»; el archivo no viaja.
- Requiere macOS 15 o posterior.

### Panel

- Renombrar un slot es con clic derecho > «Renombrar…»; el clic en el título ya no abre la edición.
- Las esquinas de un slot con degradé quedan limpias y se quitó la sombra rectangular detrás del panel.
- Abrir y cerrar el panel y cambiar de biblioteca son más rápidos, y el clic en una biblioteca responde al primer intento.
- «Historial» y «Arrastrá a un slot» quedan alineados con los bordes de las filas.
- La primera línea de una card de texto muestra la cantidad de palabras. El fondo predeterminado de los slots es Piedra (#E6E3DE) y los colores a elegir son los de Dante, con un círculo de muestra.
- Soltar un slot o un ítem del historial sobre otra biblioteca lo guarda en su primer slot vacío; si no hay, avisa. Al esperar sobre una biblioteca y soltar en un slot, se mueve el slot que arrastrabas.

### Avisos

- Al copiar, el sonido y el aviso salen en el instante del clic y el panel se cierra en paralelo.
- Todos los avisos salen en una barra negra pegada al borde de arriba (con número de slot, nombre y estado cuando corresponde). Si el aviso del notch está apagado, se usa el cartel del panel.
- La barra de slots del notch se cierra más rápido.

### Ajustes

- Rediseño: barra lateral de cápsulas, título grande y transición entre pestañas. Atajos queda con el atajo del panel y los conflictos; los de cada slot se editan desde el panel.
- Al cerrar Ajustes, el panel que se reabre se puede cerrar con Esc.

## [1.0.0] — 2026-11-08

La primera versión completa de Slots.

### Notch

- Se puede arrastrar un archivo hacia el notch: la barra se abre sola y lo soltás sobre un slot.
- En Ajustes hay un interruptor para desactivar la barra del notch.

### Privacidad

- Uso anónimo opcional, apagado por defecto. Se ofrece en el onboarding (y una sola vez a quienes ya lo completaron) y se cambia en Ajustes → General → Privacidad. Solo cuenta qué funciones se usan: nunca lo que copiás, nombres de archivos, bibliotecas o slots, ni quién sos.

### Actualizaciones

- Si hay una versión nueva mientras trabajás, aparece un aviso en el notch y una línea «Actualización disponible» arriba del menú del ícono.

### Ajustes

- Se quitó la pestaña «Slots» y la sección de depuración. Los textos ya no dicen «⌘» donde va el ícono de la app.

### Historial

- Al pasar el mouse, la sombra de la fila ya no se corta a los costados ni se ve en las letras: la fila pasa a papel opaco, como las cards de los slots.

### Licencia

- La prueba gratuita pasa de 90 a 30 días. Quien instaló hace más de 30 días y no tiene licencia queda con el slot 1 al actualizar.

### Interno

- Los slots viven en un solo lugar. Al abrir por primera vez se hace una copia de seguridad en `Application Support/HotSlot/Backups/`.

## [0.24.0] — 2026-11-07

### Barra del notch

- Al pasar el mouse por el notch (o por el centro de la barra de menú en Macs sin notch) baja una barra con los 5 slots y las bibliotecas, con el mismo estilo del panel.
- Un clic en un slot con contenido copia o pega según Ajustes. En un slot vacío guarda el portapapeles. Cada slot muestra su atajo.
- Un botón redondo abre el panel completo. La barra se cierra sola tras cualquier clic y no se abre con el panel, Ajustes o el onboarding visibles.

### Archivos

- Los archivos y carpetas se pueden guardar en slots y aparecen en el historial. Se guarda una referencia (no una copia) y se sigue el archivo si se renombra o se mueve.
- Copiar un archivo en Finder lo guarda como archivo, no como su nombre. También se puede soltar uno sobre un slot del panel.
- Un archivo por slot. Si ya no está en su lugar, el slot lo avisa y el portapapeles no se toca.

### Panel

- Hover unificado: sombra más marcada y un leve agrandado en slots, bibliotecas y botones. Las filas del historial solo cambian la sombra.

## [0.23.0] — 2026-11-07

### Panel

- El clic en un slot o en el historial copia al portapapeles. En Ajustes se puede volver a pegar donde estaba el cursor. Los atajos siguen pegando.
- Al hacer clic, el slot se llena de su color un instante antes de cerrar. En el historial solo cambia el fondo a papel y el texto sigue visible.
- Hover unificado: la misma sombra en slots con contenido, historial, bibliotecas y «+». El «+» hace un pulso al crear una biblioteca.
- El fondo predeterminado de un slot con contenido es papel. Vaciarlo muestra el estilo vacío, recuerda el color y lo restaura al guardar, con una transición.
- El aviso del notch sigue negro al copiar, guardar o pegar. Pasa a naranja cuando pide una acción (slot vacío o permiso de Accesibilidad).

## [0.22.1] — 2026-11-05

### Slots

- La cruz y el atajo usan la misma pastilla: arena en cards claras, blanca sobre imagen o fondo oscuro. Ya no desaparece el fondo del atajo al pasar el mouse.
- Al aparecer la cruz, «Slot N» se corre a la derecha en vez de quedar debajo.

## [0.22.0] — 2026-11-05

### Historial

- El texto conserva los saltos de línea. Cerrado muestra 2 renglones; al pasar el mouse, hasta 8, y solo si algo quedó cortado.
- Pin arriba a la derecha, solo el ícono (fondo blanco únicamente sobre la imagen agrandada). Fijado: contorno naranja.

### Pegado

- Al pegar desde el historial o un slot se conserva el formato original (negrita y demás) cuando la app de destino lo acepta; si no, texto plano.

## [0.21.0] — 2026-11-05

### Accesibilidad

- Vuelve el aviso del sistema para pedir Accesibilidad (onboarding y Ajustes → Permisos). La causa era App Sandbox, que bloquea el aviso; la app se distribuye sin sandbox (DMG Developer ID notarizado).
- El aviso se trae al frente: antes quedaba tapado por las ventanas flotantes de Slots. Ajustes del Sistema solo se abre si el aviso no aparece.
- Ya no se pide permiso de Automatización.
- Migración única de historial, slots, imágenes y preferencias desde el contenedor del sandbox.

### Bibliotecas

- Arrastre propio para reordenar: las pills se separan, queda un fantasma en el lugar de origen y la pill vuela a su posición al soltar.
- Tacho estilo Instagram al arrastrar; eliminar con confirmación y opción «No volver a preguntar» (también en Ajustes).
- Animación al cambiar de biblioteca.
- Botón principal naranja en todos los avisos de la app.

## [0.20.1] — 2026-11-03

### Panel (revisión UX — probar antes de dar por cerrado)

- Bibliotecas: reorden con marca de inserción; tacho fijo visible; renombrar en menú contextual; drag de biblioteca separado del de slots.
- Slot/historial ya no actúan al soltar en pills del footer (solo slots o menú «Mover a…»).
- Historial/slots: hovers con borde en lugar de sombras recortadas; menos clip agresivo en el panel.

### Docs

- `DECISIONES-UX-PANEL.md` y checklist en estado **en revisión**.

## [0.20.0] — 2026-11-03

### Panel UX (handoff + mejoras Gianluca)

- Historial: pin al hover (sin fondo); peek de imagen y expansión de texto largo.
- Slots: título abajo, renombrar inline, cruz vaciar a la izquierda, contenido real en card, imagen recortada al marco.
- Atajos: chip contextual guardar/pegar; popover compacto de grabación.
- Bibliotecas: reorden por drag, tacho al arrastrar, eliminar con confirmación; fondos de slot (handoff + degradé naranja).
- Apertura del panel más rápida; cabecera alineada; modales overlay (eliminar biblioteca).

### Otros

- Notch aviso en AppKit; menú barra y TCC dev (copiar a Aplicaciones); guía `docs/PRUEBA-MAC-REDISENO.md` y `docs/DECISIONES-UX-PANEL.md`.

## [0.19.0] — 2026-11-02

### Rediseño macOS (handoff Dante)

- Panel principal alineado a `Main`: grilla 3×2, cabecera, historial, footer, vidrio y tokens Inter Tight.
- Icono de menú desde marca Slots; fixture «Cargar ejemplo» coherente con el mock.
- Modales del panel vía overlay (nueva biblioteca y elegir slot al guardar); corrige `.sheet` que no abría en `NSPanel`.

### Docs

- `docs/DESVIOS-DISENO-DANTE.md` para validación con diseño.

## [0.18.4] — 2026-11-01

### UX

- Panel se cierra al abrir Ajustes/Licencia; misma posición diagonal; vuelve al cerrar Ajustes.
- Ajustes flotante sin ocultarse al usar otra app o la barra de menú; barra de menú no cierra el panel con Ajustes abiertos.
- Fondo del panel ignora clics en la barra de menú; scroll a Licencia sin mover la ventana.

### Accesibilidad

- TCC: `kCFBooleanTrue`, ventana principal, reintento de posición; diagnóstico en Permisos.

## [0.18.3] — 2026-11-01

### UX

- Ajustes en ventana normal (no flota sobre otras apps); scroll a Licencia desde el panel.
- Accesibilidad: activación más fiable antes del aviso TCC (ventana clave + `.regular`).

## [0.18.2] — 2026-11-01

### UX

- Onboarding centrado, fondo no bloqueante, se oculta al cambiar de app.
- Accesibilidad unificada (onboarding + Ajustes); menú barra: Licencia / Comprar; panel ⋯ Salir.
- Semilla del clip actual al instalar; guía barra de menú.

### Producto

- Activación de licencia **Lemon Squeezy** (UUID); checkout en `purchase.html`.

## [0.18.1] — 2026-10-26

### UX

- Al pegar sin Accesibilidad: **diálogo nativo del sistema** primero (sin abrir Ajustes automáticamente).
- Aviso único si el ⌘ no cabe en la barra de menú; `autosaveName` en el ítem.

### Producto (base)

- **Trial 90 días** desde primera instalación; después solo **slot 1** sin licencia.
- Activación de clave en Ajustes; `docs/purchase.html` y `docs/MONETIZATION.md`.
- Script de release: `release.env.local`, perfil `notarytool` en Llavero.

## [0.18.0] — 2026-10-25

### Marca y UX

- Nombre visible **Slots** (Finder, UI, web). Bundle ID interno sin cambios (`com.hotslot.app`).
- Icono **⌘** gris / vidrio en Dock; barra de menú con SF Symbol template.
- Landing **Slots** (descarga `Slots-0.18.0.dmg`, favicon, copy slots-first).
- Atajo del panel editable desde el **badge en la barra de búsqueda** (y en Ajustes → Atajos).
- Dos badges por slot (pegar + guardar); ancho fijo para que el popover no salte al grabar.

### Correcciones

- **Esc** cierra el panel con la misma animación que clic fuera.
- Atajos globales estables tras grabar (`onKeyUp` + `reloadFromStorage` sin carreras).
- Doble clic en **Aplicaciones** o reabrir la app muestra el panel (app de barra de menú).
- Acento de UI gris (ya no azul del icono viejo).
- Accesibilidad: enlace a Ajustes del Sistema más fiable.

## [0.17.0] — 2026-10-25

### Mejoras

- Un solo flujo de **Ajustes** (sin ventana duplicada de SwiftUI); ventana por encima del panel.
- Al cerrar Ajustes, el panel **solo se reabre** si estaba abierto antes.
- **Atajos desde el panel:** clic en el badge del slot → editar pegar/guardar.
- Atajos aplicados al vuelo al grabarlos (sin relanzar la app).
- **Menu bar:** icono `clipboard.fill` más visible.
- **Sparkle** integrado (menú “Buscar actualizaciones…”); appcast y clave pública pendientes en el primer release con updates.

## [0.16.0] — 2026-10-08

### Distribución directa (fuera de Mac App Store)

- Pegado automático restaurado con **Accesibilidad + CGEvent** (comportamiento validado en v0.15.0).
- Mejor detección de app destino al abrir el panel (`captureForUpcomingPaste`).
- Panel no roba foco al abrirse (`orderFrontRegardless`).
- Documentación de release: `docs/DIRECT_DOWNLOAD.md`, script `scripts/release-direct.sh`.

### Removido

- Experimento v0.15.1 (System Events / Automatización sin Accesibilidad) — no cumplía la UX esperada.

## [0.15.0] — 2026-10

- Onboarding, sandbox, preparación App Store (build rechazado por Accesibilidad en revisión).

## Versiones anteriores

Ver tabla en [README.md](README.md).
