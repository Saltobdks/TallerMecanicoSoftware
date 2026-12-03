# SPEC: UC-OR-02 - Diagnóstico, cotización y autorización

Estado: en ejecución
Solicitud de origen: tercera fase de órdenes de reparación, con checklist técnico, cotización versionada, respuesta del cliente, avisos locales y segundo factor al iniciar sesión.
Objetivo observable: el mecánico documenta una inspección técnica con evidencia; el sistema genera una cotización versionada, deja constancia de si el cliente la autorizó o rechazó y registra los avisos que se enviarían a su correo. Cada acceso requiere contraseña y un código temporal.

## Alcance cerrado

Incluido:

- Checklist técnico por orden en diagnóstico, con inspección de frenos, bolsas de aire, aceite, luces, rotación de llantas, filtro de aire, batería, refrigerante, suspensión y escáner básico.
- Hallazgos, recomendación, resultado y evidencia JPG/PNG por punto; sólo el mecánico asignado lo puede registrar.
- PDF imprimible de checklist y PDF de una versión concreta de cotización.
- Versiones incrementales de cotización derivadas de un checklist terminado; una decisión externa del cliente (`AUTORIZADA` o `RECHAZADA`) con canal y nota, registrada por el mecánico asignado.
- Bandeja local persistida de avisos: orden recibida, checklist/cotización y decisión. No se usa SMTP ni se contacta correo externo.
- Inicio de sesión en dos pasos: contraseña válida inicia un reto de seis dígitos con vigencia de 10 minutos; la validación correcta emite el JWT.
- En modo local de desarrollo, el código se devuelve únicamente para pruebas y se deja constancia en la bandeja local. En producción debe desactivarse la exposición del código.
- Interfaz de órdenes para completar checklist, adjuntar evidencia, crear versiones, decidir y abrir PDF; interfaz de acceso para el código 2FA.
- Documentación de contrato y operación.

Excluido: SMTP real, entregabilidad de correo, firma digital, aprobación por enlace público, facturación, inventario, pagos, agenda y cierre de reparación.

## Requisitos, reglas y aceptación

- DIA-REQ-001: el mecánico asignado registra un checklist de inspección con hallazgos, recomendación, resultado y evidencia opcional.
- DIA-BR-001: una orden debe estar `EN_DIAGNOSTICO`; cada punto se captura una vez por checklist y sólo el responsable asignado puede modificarlo.
- DIA-AC-001: dado un mecánico asignado y una orden en diagnóstico, cuando completa todos los puntos, entonces se guarda el checklist, se audita y `GET checklist.pdf` devuelve un PDF legible.
- DIA-REQ-002: se conserva una cotización por versión y se registra la respuesta recibida externamente del cliente.
- DIA-BR-002: una cotización nueva exige checklist completo; una versión decidida es inmutable y sólo se decide una vez.
- DIA-AC-002: dado un checklist completo, cuando se registra una cotización, entonces recibe una versión incremental y al autorizar/rechazar se guardan estado, canal, fecha, actor y auditoría.
- DIA-REQ-003: el cliente queda informado mediante avisos locales de recepción, cotización/checklist y resolución.
- DIA-AC-003: al crear orden, cotización y decisión se crea un aviso con destinatario del cliente y resumen; se consulta desde la ficha sin revelar contenido ajeno.
- AUTH-REQ-001: cada inicio de sesión requiere un código de segundo factor enviado a la cuenta asociada.
- AUTH-AC-001: con contraseña correcta, `POST /auth/login` no entrega JWT y crea reto temporal; al verificar el código correcto antes de 10 minutos, entrega JWT; código incorrecto, usado o expirado no inicia sesión.

## Diseño y decisiones

- DIA-DEC-001: el correo local se modela como una salida persistida, no como SMTP. Es el mínimo verificable para desarrollo sin credenciales ni envío externo.
- DIA-DEC-002: una cotización almacena `version`, `decision`, `decisionChannel`, `decidedAt` y conserva sus conceptos. El PDF acepta `quotationId` para descargar una revisión concreta.
- AUTH-DEC-001: los retos 2FA se almacenan con hash BCrypt, vencimiento, estado de consumo y límite de intentos. El código en claro no se persiste.

## Trazabilidad inicial

| Requisito | Criterio | Tarea | Validación |
| --- | --- | --- | --- |
| DIA-REQ-001 | DIA-AC-001 | Checklist, API, PDF y UI | Maven, PDF y build Vite |
| DIA-REQ-002 | DIA-AC-002 | Versionado y decisión | Maven y flujo HTTP local |
| DIA-REQ-003 | DIA-AC-003 | Bandeja local/auditoría | Inspección API y Maven |
| AUTH-REQ-001 | AUTH-AC-001 | Reto 2FA y pantalla de acceso | Maven y build Vite |

Riesgos y pendientes: la exposición de `developmentCode` es exclusiva de desarrollo local y se controla por configuración. La migración permanece gestionada por Hibernate en este entorno; el esquema SQL se actualiza como referencia de instalación.
