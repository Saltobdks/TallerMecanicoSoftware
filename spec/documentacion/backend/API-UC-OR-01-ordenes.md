# API — UC-OR-01 Órdenes de reparación

Base: `http://localhost:8080/api`. Todas las rutas usan `Authorization: Bearer <JWT>`.

## Permisos

| Rol | Capacidades |
| --- | --- |
| `SECRETARIA` | Recibe/corrige datos, adjunta evidencia, consulta y cotiza. |
| `ASESOR_SERVICIO`, `GERENTE` | Consulta, asigna técnico, entrega a diagnóstico y cotiza. |
| `MECANICO` | Consulta únicamente sus asignaciones y cotiza después de diagnóstico. |
| `ADMINISTRADOR`, `SUPERADMIN` | Todas las acciones; cancelan excepciones. |

`MECANICO` es el rol técnico ya existente. La asignación exige un mecánico activo. Aún no existe asociación usuario–taller, por lo que esa restricción de sucursal queda pendiente.

## Contrato

| Método y ruta | Uso | Rol |
| --- | --- | --- |
| `POST /repair-orders` | Crea recepción y folio | Recepción |
| `GET /repair-orders?workshopId=&page=0&size=10&status=` | Lista paginada, máximo 25 | Operativo |
| `GET /repair-orders/{id}?workshopId=` | Ficha, evidencia, auditoría y cotizaciones | Operativo / técnico asignado |
| `PUT /repair-orders/{id}/reception?workshopId=` | Corrige ingreso | Recepción |
| `POST /repair-orders/{id}/evidence?workshopId=` | Añade imagen | Recepción |
| `GET /repair-orders/assignees?workshopId=` | Mecánicos activos | Asesoría |
| `PATCH /repair-orders/{id}/assignee?workshopId=` | Asigna responsable | Asesoría |
| `PATCH /repair-orders/{id}/diagnosis?workshopId=` | Entrega a diagnóstico | Asesoría |
| `POST /repair-orders/{id}/quotation?workshopId=` | Registra una revisión | Operativo |
| `GET /repair-orders/{id}/quotation.pdf?workshopId=` | Descarga último PDF | Operativo |
| `PATCH /repair-orders/{id}/complete?workshopId=` | Finaliza orden y registra salida | Asesoría |
| `PATCH /repair-orders/{id}/cancel?workshopId=` | Cancela con motivo | Administración |

### Crear recepción

```json
{
  "workshopId": 1, "customerId": 7, "vehicleId": 12,
  "odometer": 45600, "fuelLevel": "1/2", "complaint": "Ruido al frenar",
  "receptionNotes": "Cliente solicita revisión hoy",
  "evidence": [{"image":"data:image/jpeg;base64,..."}]
}
```

La evidencia es opcional: hasta cuatro JPG/PNG/WEBP, cada una de máximo 3 MiB. La interfaz de recepción ofrece JPG/PNG; la compatibilidad WEBP queda disponible para consumidores existentes de la API. Cliente, vehículo y taller deben corresponder; el vehículo debe estar activo. La respuesta `201` incluye `orderId`, `folio` y mensaje. Folio, cliente y vehículo son inmutables.

### Cotización

```json
{
  "technicalDiagnosis": "Pastillas delanteras desgastadas; se recomienda reemplazo.",
  "items": [
    {"type":"PIEZA","description":"Pastillas de freno delanteras","quantity":1,"unitPrice":850.00},
    {"type":"MANO_DE_OBRA","description":"Instalación y ajuste","quantity":1,"unitPrice":450.00}
  ],
  "notes":"Importes incluyen mano de obra cuando aplique"
}
```

Sólo se admite en `EN_DIAGNOSTICO` y crea una revisión conservando las anteriores. Cada concepto se clasifica como `PIEZA`, `MANO_DE_OBRA` o `SERVICIO`; calcula subtotal, IVA 16 % y total con dos decimales. El PDF toma automáticamente de la orden el nombre, teléfono, correo y domicilio del cliente, así como vehículo, falla reportada, diagnóstico, conceptos e importes.

### Reglas y errores

Estados: `RECIBIDA`, `EN_DIAGNOSTICO`, `TERMINADA`, `CANCELADA`. La fecha/hora de ingreso se genera al crear la recepción. Finalizar exige que la orden esté en diagnóstico y tenga cotización; registra la fecha/hora de salida y bloquea nuevas mutaciones. Diagnóstico exige responsable. Cancelar conserva historial y bloquea toda operación mutable posterior. Se auditan creación, corrección, evidencia, asignación, entrega, cotización, finalización y cancelación.

- `400`: entrada o evidencia inválida; página fuera de rango.
- `403`: rol insuficiente o técnico accediendo una orden ajena.
- `404`: recurso inexistente/no visible.
- `409`: vehículo inactivo, sin responsable, orden entregada o cancelada.

Hibernate crea en desarrollo `ordenes_reparacion`, `orden_evidencias`, `orden_auditoria`, `cotizaciones` y `cotizacion_conceptos`; `backend/src/main/resources/schema.sql` contiene el equivalente MySQL. El proyecto aún usa `ddl-auto=update`; una migración versionada es una mejora futura.
