# Frontend — UC-CV-07: vehículos

## Acceso y navegación

La página está disponible en `/vehicle.html` y se integra al `AppShell` mediante la opción **Vehículos**. La sesión se obtiene del almacenamiento local existente. La visibilidad de la interfaz no sustituye la autorización: el backend es quien permite o rechaza la operación según el rol.

## Flujo de alta

1. Selecciona un taller.
2. La pantalla solicita los clientes asociados a ese taller.
3. Selecciona el cliente e ingresa placa, marca, modelo y año; VIN y color son opcionales.
4. Al enviar, la interfaz ejecuta `POST /api/vehicles` con el JWT y muestra el mensaje de resultado.

Los campos usan validación HTML para placa, VIN y rango de año; el backend vuelve a validar cada dato. El selector carga la primera página de clientes (máximo 10), acorde con el contrato actual de clientes.

## Consulta

El segundo panel requiere un taller y permite filtrar por placa. Consume `GET /api/vehicles?workshopId=…&placa=…` y muestra placa, vehículo, año, cliente y VIN. Si no existen coincidencias, se muestra un estado vacío.

## Estados visibles

- Botón deshabilitado mientras se registra.
- Mensaje de éxito con folio devuelto por la API.
- Mensaje de conexión si la API no responde.
- Mensaje de validación o negocio devuelto por la API para errores HTTP.

## Verificación

`npm run build` genera `dist/vehicle.html` correctamente. Para usar la pantalla localmente, iniciar la API en `http://localhost:8080` y Vite en `http://localhost:5173`.
