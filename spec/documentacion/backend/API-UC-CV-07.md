# Backend — UC-CV-07: vehículos

## Propósito

El módulo registra y consulta vehículos vinculados a un cliente y a un taller. El cliente debe estar previamente asociado con el taller; la autorización se aplica en el servicio de backend, no en la interfaz.

## Seguridad

Todas las rutas requieren `Authorization: Bearer <JWT>`. Pueden operar `SUPERADMIN`, `ADMINISTRADOR`, `GERENTE` y `SECRETARIA`. Una solicitud sin sesión se rechaza con `403`.

## Contrato HTTP

### Registrar vehículo

`POST /api/vehicles` devuelve `201 Created`.

```json
{
  "customerId": 12,
  "workshopId": 3,
  "placa": "ABC-123",
  "vin": "1HGCM82633A004352",
  "marca": "Honda",
  "modelo": "Civic",
  "anio": 2024,
  "color": "Gris"
}
```

Respuesta: `{"vehicleId": 45, "message": "Vehículo registrado correctamente."}`.

`placa` admite 5 a 10 caracteres alfanuméricos o guion. El VIN es opcional y, si existe, debe tener 17 caracteres válidos. `anio` debe estar entre 1900 y 2100. La placa se normaliza a mayúsculas.

Errores esperados: `400` por validación o cliente ajeno al taller, `404` por cliente/taller inexistente y `409` por placa repetida dentro del taller o VIN repetido.

### Consultar vehículos

- `GET /api/vehicles?workshopId=3`: lista vehículos del taller.
- `GET /api/vehicles?workshopId=3&placa=ABC`: filtra por fragmento de placa.
- `GET /api/vehicles/45?workshopId=3`: consulta un vehículo dentro del taller indicado.

La respuesta incluye identificadores de taller y cliente, nombre del cliente, placa, VIN, marca, modelo, año y color. Un vehículo que no pertenece al taller solicitado devuelve `404`.

## Persistencia y operación

La tabla `vehiculos` tiene FK a `clientes`, referencia a `talleres`, unicidad por `(taller_id, placa)`, VIN único cuando se captura e índice por `cliente_id`. Para desarrollo se crea con Hibernate y el DDL también está en `backend/src/main/resources/schema.sql`; en producción debe aplicarse mediante una migración controlada.

Validación realizada localmente: compilación Maven, consulta autenticada `200`, solicitud incompleta `400` y consulta sin token `403`. No se insertaron datos de prueba.
