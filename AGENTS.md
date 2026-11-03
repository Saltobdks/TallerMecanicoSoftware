# Guía del Repositorio

## Estructura del Proyecto y Organización de Módulos

Este repositorio contiene el cliente React/Vite en `frontend/` y la API Spring Boot en `backend/`. Las páginas y componentes compartidos del frontend están en `frontend/src/`; las páginas HTML de entrada de Vite están en `frontend/*.html`. El código Java se organiza por funcionalidad en `backend/src/main/java/mx/taller/` (por ejemplo, `auth/`, `security/`, `customer/` y `workshop/`). La configuración, el esquema SQL y el catálogo local SEPOMEX están en `backend/src/main/resources/`. Los recursos Docker se definen en `docker-compose.yml` en la raíz.

## Comandos de Desarrollo, Compilación y Pruebas

Ejecuta cada comando desde el módulo indicado:

- `docker compose --env-file .env up -d` — inicia MySQL localmente.
- `cd backend && mvn spring-boot:run` — inicia la API en `http://localhost:8080`.
- `cd backend && mvn -q -DskipTests compile` — compila el código de producción.
- `cd backend && mvn test` — ejecuta las pruebas del backend.
- `cd frontend && npm install` — instala dependencias del frontend.
- `cd frontend && npm run dev` — sirve la interfaz Vite en `http://localhost:5173`.
- `cd frontend && npm run build` — genera el build de producción en `frontend/dist/`.

## Estilo de Código y Convenciones de Nombres

Usa Java 21 y convenciones de Spring: clases en PascalCase, campos y métodos en camelCase, y DTOs/controladores/servicios/repositorios por funcionalidad. La autorización debe mantenerse en los servicios del backend; las comprobaciones de rol del frontend son sólo de presentación. Usa componentes funcionales React y manejadores de estado en camelCase. Respeta el formato compacto de los archivos cercanos; actualmente no hay formatter ni linter configurado.

## Guía de Pruebas

Coloca pruebas Java en `backend/src/test/java/`, reflejando el paquete de producción, y nómbralas `*Test`. Cubre validaciones, duplicados, restricciones de rol y paginación. Usa datos de prueba aislados; nunca elimines registros compartidos de MySQL. No existe un script de pruebas frontend; como mínimo ejecuta `npm run build` antes de entregar cambios de interfaz.

## Commits y Pull Requests

Sigue la convención breve existente en español: `feat: ...`, `fix: ...` o `docs: ...` (por ejemplo, `feat: paginación de clientes`). Mantén cada commit enfocado. Los PR deben explicar el módulo afectado, pruebas realizadas, cambios de configuración o base de datos, e incluir capturas para cambios visuales. Nunca incluyas `.env`, secretos JWT, contraseñas de base de datos ni credenciales de producción.

## Seguridad y Configuración

Copia `.env.example` como `.env` para el entorno local y rota todos los secretos de ejemplo. Mantén JWT, cifrado y base de datos en variables de entorno. Conserva el uso de BCrypt y las comprobaciones de rol del lado servidor al modificar endpoints.
