# Interfaz — UC-OR-01 Órdenes de reparación

La página `/orders.html` se integra como **Órdenes** en el menú lateral. Su entrada es `frontend/src/orders.jsx`; reutiliza los estilos de formulario de `frontend/src/customer.css`.

## Flujo

1. Selecciona taller, estado opcional y **Consultar órdenes**. La tabla pagina de diez en diez.
2. Recepción selecciona cliente y un vehículo activo de ese cliente, registra kilometraje, combustible, falla, notas y hasta cuatro fotografías. El aviso muestra el folio generado.
3. **Ver** abre la ficha. Recepción corrige datos de ingreso y adjunta imágenes; no cambia folio, cliente ni vehículo.
4. Asesoría selecciona un mecánico activo y usa **Entregar a diagnóstico**. Se requiere responsable.
5. En diagnóstico se puede registrar una cotización y descargar su PDF. La interfaz inicial captura un concepto por operación; el backend conserva revisiones.
6. Administración cancela introduciendo un motivo. Una orden cancelada ya no muestra acciones mutables.

## Roles y estados

La UI solamente guía y oculta controles: el servidor aplica la autorización. `MECANICO` ve Órdenes pero recibe únicamente asignaciones propias; Clientes y Vehículos se ocultan del menú de ese rol. Se validan formato/tamaño de fotos en navegador y servidor. La expiración de JWT redirige al inicio de sesión.

## Límite conocido

El selector de responsables enumera mecánicos activos del sistema porque aún no hay relación usuario–taller. No debe describirse como asignación por sucursal hasta implementar esa relación.
