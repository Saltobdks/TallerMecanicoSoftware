---
name: registro-agentes-taller
description: Registro y protocolo de coordinación para los perfiles definidos en spec/agentes.
version: 1.0.0
language: es
---

# Registro de agentes y coordinación

## Perfiles registrados

| ID | Archivo | Responsabilidad | Raíces autorizadas |
| --- | --- | --- | --- |
| `orquestador` | `orquestador/orquestador.md` | Alcance, SPEC, asignación, integración y cierre | Todo el repositorio, sólo para integrar cambios aprobados |
| `skill-backend` | `skills/skills.md` | Reglas técnicas Spring Boot/REST | Consulta; guía para backend |
| `frontend` | `frontend/frontend.md` | React/Vite, flujos visuales y build | `frontend/` |
| `documentador-backend` | `documentacion/backend/documentacion_backend.md` | Contratos API y operación | Documentación aprobada; no lógica Java |
| `documentador-frontend` | `documentacion/frontend/documentacion_frontend.md` | UI, rutas y flujos React/Vite | Documentación aprobada; no lógica UI |

## Activación obligatoria

El orquestador lee este registro, `skills/skills.md` y los cuatro perfiles antes de asignar una implementación. Todos reciben el resumen de SPEC; sólo el perfil cuyo dominio esté afectado modifica archivos. Los documentadores realizan una revisión de cierre: si no hay impacto documental, registran “sin cambios requeridos” con fundamento.

## Contrato de asignación

Cada encargo debe incluir `TASK`, `REQ/AC`, contexto confirmado, archivos permitidos, archivos prohibidos, contrato que se conserva, entregable, validación y condición de bloqueo. Ningún perfil amplía el alcance ni altera archivos de otro perfil. El orquestador integra resultados secuencialmente y valida antes de cerrar.
