# SPEC: UC-CV-07 — Alta y consulta de vehículo

Estado: implementado y validado localmente

## Alcance

Registrar vehículos asociados a un cliente y taller existentes, y consultarlos por taller, placa o identificador. No se reorganiza la arquitectura ni se modifican módulos no relacionados.

## Requisitos y aceptación

- `CV-REQ-001`: Un operador de clientes registra un vehículo con cliente, taller, placa, marca, modelo y año.
- `CV-REQ-002`: El sistema conserva la asociación con el cliente y el taller.
- `CV-REQ-003`: Un operador autorizado consulta vehículos sólo dentro del taller seleccionado.
- `CV-BR-001`: El cliente debe pertenecer al taller indicado.
- `CV-BR-002`: La placa es única dentro de un taller; el VIN es único si se proporciona.
- `CV-AC-001`: Dado un cliente asociado al taller, cuando se registra un vehículo válido, entonces se devuelve `201` y puede consultarse.
- `CV-AC-002`: Dado un vehículo del taller, cuando se consulta por placa o ID, entonces se muestran datos de vehículo, cliente y taller.
- `CV-AC-003`: Una placa duplicada en el mismo taller devuelve `409`; un cliente fuera del taller devuelve `400`.
- `CV-AC-004`: Sin token o con rol no autorizado, el acceso se rechaza.

## Diseño aprobado

Se añade `vehiculos` con FK a `clientes` y referencia al taller. Endpoints: `POST /api/vehicles`, `GET /api/vehicles`, y `GET /api/vehicles/{id}`. La interfaz se publica en `vehicle.html`, con formulario y listado. Roles permitidos: Superadmin, Administrador, Gerente y Secretaría, igual que clientes.

## Tareas y evidencia

- `CV-TASK-001 → CV-REQ-001/002`: entidad, repositorio, DTO, servicio, controlador y esquema.
- `CV-TASK-002 → CV-REQ-003`: consultas filtradas por taller y validaciones.
- `CV-TASK-003 → CV-REQ-001/003`: pantalla React y enlace de navegación.
- `CV-TEST-001 → CV-AC-001..004`: compilación y build; pruebas HTTP manuales seguras cuando exista entorno.

## Evidencia de validación

- `mvn -q -DskipTests compile` completó correctamente en `backend/`.
- `npm run build` completó correctamente en `frontend/` e incluyó `vehicle.html`.
- Con una sesión administrativa local, `GET /api/vehicles?workshopId=1` devolvió `200` y una colección vacía; no se agregaron datos de prueba.
- `POST /api/vehicles` con cuerpo incompleto devolvió `400`.
- La misma consulta sin token devolvió `403`.
- Hibernate creó `vehiculos` en MySQL local con las columnas y restricciones requeridas.
