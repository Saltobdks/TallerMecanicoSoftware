# SPEC: UC-OR-01 — Órdenes de reparación

Estado: en ejecución
Solicitud de origen: implementar el primer caso de uso de la fase 2 para recepción, operación y cotización de órdenes de reparación.
Objetivo observable: el personal autorizado puede registrar la recepción de un vehículo existente, obtener un folio, administrar el ingreso, asignar un responsable, enviar la orden a diagnóstico, elaborar una cotización descargable y cancelar excepcionalmente conservando la auditoría.

## Alcance y límites

Incluido:

- Orden vinculada a un taller, cliente y vehículo activos ya registrados.
- Folio único generado por el sistema, consulta paginada y consulta de detalle.
- Corrección de datos de recepción, imágenes de evidencia y bitácora de eventos.
- Asignación de técnico/mecánico, entrega interna a diagnóstico y consulta para técnicos.
- Cotización con conceptos, importes `BigDecimal`, reporte asociado al cliente/vehículo y descarga PDF.
- Cancelación administrativa con motivo y conservación de historial.
- Registro automático de fecha/hora de ingreso y de salida al finalizar una orden.
- Interfaz React/Vite, navegación, contrato de API y documentación para continuidad.

Excluido: inventario/refacciones, facturación, pago/autorización del cliente, cierre de reparación, agenda, notificaciones, firma digital, envío de correo y almacenamiento externo de archivos.

## Contexto y decisiones

- Confirmado: Spring Boot 3.5.9, Java 21, JPA/MySQL, JWT bearer y React/Vite.
- DEC-001: `SECRETARIA` representa a recepción, `GERENTE` y el nuevo `ASESOR_SERVICIO` pueden operar como asesor; `MECANICO` representa al técnico. Se mantiene `MECANICO` para no romper cuentas existentes.
- DEC-002: la evidencia se recibe como data URL de imagen JPG/PNG/WEBP de máximo 3 MiB. Es suficiente para el entorno local actual; un repositorio de archivos es una ampliación futura.
- DEC-003: el PDF se genera con PDFBox y contiene una cotización legible con datos de contacto del cliente. Cotizaciones extensas requerirán paginación como ampliación.
- DEC-004: no hay asociación usuario-taller en el modelo actual. Se valida rol, estado y existencia del responsable, y se documenta que la asignación por sucursal queda pendiente de ese futuro módulo.

## Requisitos y criterios

- ORD-REQ-001: recepción puede crear una orden con taller, cliente y vehículo vinculados, datos de ingreso y evidencia opcional.
- ORD-BR-001: cliente y vehículo deben corresponder al taller; el vehículo debe estar activo. El folio es único e inmutable.
- ORD-AC-001: dado un vehículo activo del cliente en un taller, cuando recepción crea la orden, entonces recibe `201`, un folio `OR-...` y un evento `CREACION` auditado.
- ORD-REQ-002: recepción puede consultar y corregir datos de ingreso mientras la orden no esté cancelada, y adjuntar evidencia.
- ORD-AC-002: dado una orden vigente, cuando recepción modifica sólo datos de ingreso o adjunta una imagen válida, entonces permanecen inmutables cliente/vehículo/folio y se registra el evento.
- ORD-REQ-003: asesor puede asignar un responsable técnico y entregar una orden a diagnóstico; el técnico ve únicamente sus órdenes asignadas.
- ORD-AC-003: dada una orden vigente y un usuario `MECANICO`, cuando asesor lo asigna y entrega a diagnóstico, entonces el estado es `EN_DIAGNOSTICO`, la consulta del técnico incluye la orden y ambos eventos están auditados.
- ORD-REQ-004: los operadores autorizados pueden registrar una cotización dirigida al cliente y vehículo de la orden y descargar su PDF.
- ORD-AC-004: dada una orden no cancelada con al menos un concepto válido, cuando se guarda la cotización, entonces calcula subtotal/IVA/total con `BigDecimal`, conserva el historial y `GET .../quotation.pdf` responde PDF descargable.
- ORD-REQ-006: la cotización identifica la falla reportada, incorpora un diagnóstico técnico y desglosa piezas de reemplazo, mano de obra o servicios con cantidad y precio.
- ORD-AC-006: dado un diagnóstico técnico y renglones clasificados, cuando se genera el PDF, entonces contiene falla reportada, diagnóstico, tipo de cada concepto, importes y totales.
- ORD-REQ-007: recepción puede adjuntar evidencia PNG/JPG a la recepción y consultar las imágenes desde la ficha.
- ORD-AC-007: dado un archivo PNG/JPG de máximo 3 MiB, cuando recepción lo adjunta, entonces el servidor lo conserva como evidencia auditada y la ficha permite abrirlo o descargarlo.
- ORD-REQ-008: el sistema registra automáticamente la fecha y hora de ingreso en la recepción y permite finalizar la orden registrando fecha y hora de salida.
- ORD-AC-008: dada una orden en diagnóstico con cotización, cuando asesoría la finaliza, entonces queda `TERMINADA`, conserva la fecha/hora de ingreso, registra fecha/hora de salida y audita el cierre.
- ORD-REQ-005: sólo administración puede cancelar con motivo, preservando historial.
- ORD-AC-005: dada una orden vigente, cuando administrador cancela con motivo, entonces queda `CANCELADA`, no admite nuevas mutaciones operativas y la auditoría conserva motivo y actor.
- ORD-NFR-001: los listados usan paginación estable con tamaño máximo 25; las entradas usan DTOs y validación, y no exponen entidades JPA.

## Contrato previsto

- `POST /api/repair-orders` — recepción; crea, `201`.
- `GET /api/repair-orders?workshopId=&page=&size=&status=` — roles operativos; página de órdenes.
- `GET /api/repair-orders/{id}?workshopId=` — roles autorizados; técnico sólo si asignada.
- `PUT /api/repair-orders/{id}/reception?workshopId=` — recepción.
- `POST /api/repair-orders/{id}/evidence?workshopId=` — recepción.
- `GET /api/repair-orders/assignees?workshopId=` — asesor/administración; técnicos activos.
- `PATCH /api/repair-orders/{id}/assignee?workshopId=` y `PATCH .../diagnosis` — asesor.
- `PUT /api/repair-orders/{id}/quotation?workshopId=` y `GET .../quotation.pdf` — roles operativos conforme a implementación.
- `PATCH /api/repair-orders/{id}/cancel?workshopId=` — administración.
- `PATCH /api/repair-orders/{id}/complete?workshopId=` — asesoría; finaliza y registra la salida.

## Tareas y validación

| Tarea | Requisito | Archivos / evidencia |
| --- | --- | --- |
| ORD-TASK-001 | REQ-001, BR-001 | Entidades, repositorios, DTO, servicio y controlador `repairorder` |
| ORD-TASK-002 | REQ-002, REQ-003, REQ-005 | Autorización por rol, transiciones, auditoría y restricciones de estado |
| ORD-TASK-003 | REQ-004 | Cotización, cálculo monetario y respuesta PDF |
| ORD-TASK-006 | REQ-006 | Diagnóstico técnico y desglose de piezas/servicios en API, UI y PDF |
| ORD-TASK-007 | REQ-007 | Selector, validación y galería de evidencia en la interfaz |
| ORD-TASK-008 | REQ-008 | Estado terminada, fechas de ingreso/salida, transición y auditoría |
| ORD-TASK-004 | REQ-001 a REQ-005 | `orders.html`, React, navegación y estilos |
| ORD-TASK-005 | Todos | documentación de API/UI y validación Maven/Vite |

Riesgos y pendientes: los cambios de esquema se aplican por Hibernate en desarrollo (`ddl-auto=update`), pues el proyecto no cuenta con Flyway/Liquibase. La asociación de usuarios a talleres no existe todavía y no se inventará en este caso de uso.
