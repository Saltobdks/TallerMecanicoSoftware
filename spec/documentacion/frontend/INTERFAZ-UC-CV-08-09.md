# Frontend — UC-CV-08 y UC-CV-09: actualizar y desactivar vehículo

En `/vehicle.html`, la tabla de vehículos incorpora estado y acciones.

1. **Editar** carga la ficha en el formulario superior. Cliente y taller se muestran bloqueados para conservar la asociación existente; se pueden editar placa, VIN, marca, modelo, año y color.
2. **Guardar cambios** consume el contrato `PUT` y vuelve a consultar la tabla.
3. **Desactivar** muestra una confirmación antes de enviar el cambio. Un vehículo activo muestra un botón rojo; después de desactivarse, se muestra como desactivado y su botón verde permite reactivarlo.
4. Todos los selectores de los formularios que usan `customer.css` tienen borde, espaciado, foco y estado deshabilitado coherentes con los demás campos de la interfaz.

La tabla de clientes ya usa la API paginada: muestra 10 registros por página, total y botones Anterior/Siguiente. La interfaz muestra mensajes de éxito, errores de negocio y falta de conexión.
