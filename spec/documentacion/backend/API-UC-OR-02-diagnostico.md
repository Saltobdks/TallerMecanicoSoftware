# API - UC-OR-02 Diagnóstico y autorización

Todas las rutas requieren `Authorization: Bearer <JWT>`, salvo acceso 2FA. La base es `http://localhost:8080/api`.

## Diagnóstico técnico

| Ruta | Uso | Rol efectivo |
| --- | --- | --- |
| `POST /repair-orders/{id}/checklist?workshopId=` | Guarda checklist de diez puntos | Mecánico asignado |
| `GET /repair-orders/{id}/checklist.pdf?workshopId=` | Abre checklist imprimible | Personal autorizado / mecánico asignado |
| `POST /repair-orders/{id}/quotation?workshopId=` | Crea nueva versión de cotización | Operador autorizado; exige checklist completo |
| `PATCH /repair-orders/{id}/quotations/{quotationId}/decision?workshopId=` | Registra autorización o rechazo externo | Mecánico asignado |
| `GET /repair-orders/{id}/quotation.pdf?workshopId=&quotationId=` | Abre una versión concreta | Operador autorizado |

El checklist contiene los puntos: Frenos, Bolsas de aire, Niveles de aceite, Luces, Rotación de llantas, Filtro de aire, Batería, Refrigerante, Suspensión y Escáner básico. Cada uno requiere resultado (`CORRECTO`, `ATENCION`, `NO_APLICA`) y hallazgo; la evidencia opcional es JPG/PNG data URL de máximo 3 MiB.

Una cotización recibe una versión incremental. La decisión se captura con `AUTORIZADA` o `RECHAZADA`, canal externo y nota opcional, y no se puede cambiar después. El detalle de orden incluye `checklists`, `quotations` y `localMail`; éste último es la bandeja de salida local de desarrollo para el correo del cliente.

## Acceso con dos factores

1. `POST /auth/login` valida usuario/correo y contraseña y devuelve `challengeId`, sin JWT.
2. `POST /auth/login/verify` recibe `{ "challengeId": "...", "code": "123456" }` y sólo entonces devuelve el JWT.

El código dura 10 minutos, permite cinco intentos y queda consumido tras usarse. En desarrollo, `LOCAL_MAIL_EXPOSE_CODE=true` agrega `developmentCode` a la respuesta para probar sin SMTP. En un entorno que entregue correo real debe establecerse `LOCAL_MAIL_EXPOSE_CODE=false`; nunca se debe exponer ese campo en producción.
