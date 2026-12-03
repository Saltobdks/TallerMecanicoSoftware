# SPEC: UC-CV-08 y UC-CV-09 — actualizar y desactivar vehículo

Estado: en ejecución

## Alcance

- `REQ-001`: editar la ficha vigente de un vehículo dentro de su taller.
- `REQ-002`: registrar una auditoría inmutable de la actualización y del cambio de estado.
- `REQ-003`: desactivar o reactivar el vehículo sin eliminarlo ni borrar su historial.
- `REQ-004`: mostrar en la interfaz un botón de estado verde para activo y rojo para desactivado, con confirmación previa.
- `REQ-005`: conservar la paginación de clientes existente, con máximo de 10 resultados por página.

Excluido: eliminar vehículos, modificar asociaciones cliente–taller durante la edición, y crear o cambiar un módulo de órdenes. El repositorio no contiene entidades ni tablas de órdenes cerradas; estos cambios no las alteran.

## Reglas y aceptación

- `BR-001`: la edición conserva cliente y taller del vehículo; sólo cambia los datos de la ficha.
- `BR-002`: una desactivación conserva el vehículo y sus auditorías.
- `AC-001`: dado un vehículo del taller, al guardar una edición válida, la ficha se actualiza y queda una auditoría con estado anterior y nuevo.
- `AC-002`: dado un vehículo activo, al confirmar su desactivación, el estado queda `DESACTIVADO`, el botón se vuelve verde para permitir activarlo y existe una auditoría.
- `AC-003`: dado un vehículo desactivado, al confirmar activarlo, el estado queda `ACTIVO` y el botón se vuelve rojo para permitir desactivarlo.
- `AC-004`: dado un listado de clientes, el servidor rechaza tamaños superiores a 10 y la pantalla muestra navegación de página.

## Diseño

- `PUT /api/vehicles/{id}?workshopId={id}` recibe sólo campos editables de la ficha.
- `PATCH /api/vehicles/{id}/status?workshopId={id}` recibe `{ "active": true|false }` y es idempotente para el estado solicitado.
- `vehiculo_auditoria` conserva acción, usuario, fecha y estados anterior/nuevo; no se expone una ruta adicional porque no fue solicitada.
- `TASK-001`: entidad, DTO, servicio, repositorio y DDL de vehículos.
- `TASK-002`: formulario, confirmación, indicador y estilos de interfaz.
- `TEST-001`: compilación Maven y build de Vite; las pruebas de integración requieren MySQL autenticado y datos de taller/vehículo.
