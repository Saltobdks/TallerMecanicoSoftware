# Interfaz — UC-OR-01 Órdenes de reparación

La página `/orders.html` se integra como **Órdenes** en el menú lateral. Su entrada es `frontend/src/orders.jsx`; reutiliza los estilos de formulario de `frontend/src/customer.css`.

## Flujo

1. Selecciona taller, estado opcional y **Consultar órdenes**. La tabla pagina de diez en diez.
2. Recepción selecciona cliente y un vehículo activo de ese cliente, registra kilometraje, combustible, falla, notas y hasta cuatro imágenes JPG o PNG (máximo 3 MiB por imagen). El aviso muestra el folio generado.
3. **Ver** abre la ficha. Recepción corrige datos de ingreso y adjunta imágenes; las miniaturas abren o descargan la evidencia. No cambia folio, cliente ni vehículo.
4. Asesoría selecciona un mecánico activo y usa **Entregar a diagnóstico**. Se requiere responsable.
5. En diagnóstico se puede registrar una cotización y el botón **Descargar PDF** descarga `cotizacion-<folio>.pdf`. El PDF toma automáticamente los datos que ya se seleccionaron en la orden: nombre, teléfono, correo y domicilio del cliente, además del vehículo. El formulario muestra la falla reportada, exige diagnóstico técnico y permite agregar renglones de pieza, mano de obra o servicio, cada uno con cantidad y precio. El backend conserva revisiones.
6. Asesoría finaliza una orden ya cotizada: cambia a **Terminada**, conserva la fecha/hora de ingreso y registra la fecha/hora de salida en la auditoría.
6. Administración cancela introduciendo un motivo. Una orden cancelada ya no muestra acciones mutables.

## Roles y estados

La UI solamente guía y oculta controles: el servidor aplica la autorización. `MECANICO` ve Órdenes pero recibe únicamente asignaciones propias; Clientes y Vehículos se ocultan del menú de ese rol. Se validan formato/tamaño de fotos en navegador y servidor. La expiración de JWT redirige al inicio de sesión.

## Límite conocido

El selector de responsables enumera mecánicos activos del sistema porque aún no hay relación usuario–taller. No debe describirse como asignación por sucursal hasta implementar esa relación.
