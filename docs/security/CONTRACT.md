# Contrato de autenticación propuesto

## Registro

La creación de perfiles de trainer y trainee es pública: no requiere un JWT
previo. Al crear un perfil, se generan y devuelven el usuario y la contraseña.
La respuesta no incluye un JWT: el usuario obtiene uno mediante el login.
La respuesta contiene una contraseña en texto plano y debe transmitirse por
HTTPS fuera del entorno local.

## Login

El usuario envía su nombre de usuario y contraseña en el cuerpo de la solicitud.
Spring Security se integra con la lógica de `AuthenticationService` para validar
las credenciales.

Si son válidas, el endpoint devuelve un JWT firmado que identifica al usuario y
tiene una fecha de expiración.

## Protección contra fuerza bruta

Después de tres intentos de inicio de sesión fallidos, la cuenta se bloquea
durante cinco minutos. Al terminar el bloqueo, puede intentar iniciar sesión de
nuevo. Un inicio de sesión exitoso reinicia el contador de intentos fallidos.

El estado de intentos y bloqueos se almacena mediante un DAO común: en base de
datos hay una entidad por usuario, y el perfil `local` usa memoria. El estado
en memoria se pierde al reiniciar y no se comparte entre instancias. El bloqueo
se aplica al inicio de sesión; no invalida JWT emitidos anteriormente. Los
usuarios inexistentes no tienen registro de intentos y requieren una protección
adicional contra intentos masivos.

## Solicitudes protegidas

El cliente envía el JWT en el encabezado `Authorization: Bearer <token>` de
cada solicitud protegida. El registro y el login no requieren un token previo.

## Logout

Se utiliza JWT Bearer sin sesiones tradicionales. Al cerrar sesión, el token
se añade a una lista de revocados y permanece allí al menos hasta su expiración.
Cada solicitud protegida comprueba que el token sea válido y no esté revocado.

`POST /api/logout` revoca el JWT usado en la solicitud y responde 204. Otros
tokens del mismo usuario siguen siendo válidos. El filtro rechaza solicitudes
posteriores con el token revocado. La entidad y el DAO están disponibles en
memoria para el perfil `local` y en base de datos para `dev` y `prod`. Las
revocaciones en memoria se pierden al reiniciar y no se comparten entre
instancias. Las entradas expiradas se limpian cada hora, empezando una hora
después del arranque. Sigue pendiente el manejo de solicitudes simultáneas de
logout para un mismo token.
