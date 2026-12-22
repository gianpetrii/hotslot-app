# Decisiones de producto comunes

- **Nombre:** Slots (proyecto interno HotSlot).
- **Idioma:** el del sistema; inglés por defecto salvo español. Se puede cambiar en Ajustes (ES/EN). Textos fuente en español.
- **Mensaje:** slots fijos como protagonista; historial y búsqueda como complemento.
- **Precio:** ver `shared/api/license.md`.
- **Cuenta:** Firebase Auth (Apple, Google, email). Se guarda email, proveedor, nombre; la foto es local al dispositivo.
- **Datos:** slots e historial nunca se borran por falta de pago.
- **Distribución Mac:** DMG notarizado (Developer ID) + Sparkle. Sign in with Apple nativo no entra en el DMG.
- **Apariencia:** claro / oscuro / automático (sigue al sistema; por defecto Automático, a confirmar por Gian). Preferencia local al dispositivo. Detalle en `shared/design/dark-theme.md`.
