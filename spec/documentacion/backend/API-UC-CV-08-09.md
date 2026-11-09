# Backend — UC-CV-08 y UC-CV-09: actualizar y desactivar vehículo

Todas las rutas requieren `Authorization: Bearer <JWT>` de `SUPERADMIN`, `ADMINISTRADOR`, `GERENTE` o `SECRETARIA`. El servicio autoriza nuevamente cada operación.

## Actualizar ficha

`PUT /api/vehicles/{id}?workshopId={tallerId}` actualiza placa, VIN, marca, modelo, año y color. No permite cambiar cliente ni taller, para conservar la relación histórica del vehículo.

```json
{
  "placa": "ABC-123",
  "vin": "1HGCM82633A004352",
  "marca": "Honda",
  "modelo": "Civic",
  "anio": 2024,
  "color": "Gris"
}
```

Devuelve `200` con `vehicleId` y mensaje. Devuelve `400` por datos inválidos, `404` si el taller o vehículo no corresponde, y `409` por placa o VIN duplicados.

## Cambiar estado

`PATCH /api/vehicles/{id}/status?workshopId={tallerId}` recibe `{ "active": false }` para desactivar o `{ "active": true }` para reactivar. No elimina el registro. Repetir la misma solicitud deja el estado solicitado.

Las respuestas de consulta ahora incluyen `estatus` (`ACTIVO` o `DESACTIVADO`). Cada actualización y cambio de estado genera una fila en `vehiculo_auditoria` con actor, fecha y estados anterior/nuevo. El módulo no contiene ni modifica órdenes cerradas; estas operaciones no escriben tablas de órdenes.

## Persistencia

`vehiculos.estatus` inicia en `ACTIVO`. `vehiculo_auditoria` referencia al vehículo y se crea mediante JPA en desarrollo; `backend/src/main/resources/schema.sql` incluye el DDL equivalente para instalaciones controladas.
