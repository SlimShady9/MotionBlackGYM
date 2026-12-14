# Flujo de seguridad propuesto

Este diseño complementa el contrato de `CONTRACT.md`.

## Cadenas de filtros

Se proponen dos beans `SecurityFilterChain`, evaluados en orden:

1. **Actuator:** coincide con sus endpoints y exige autenticación HTTP Basic
   mediante credenciales técnicas independientes de trainers y trainees. Las
   credenciales deben mantenerse fuera del código; el acceso también debe
   restringirse por red y utilizar HTTPS. La cadena usa un `ProviderManager`
   propio, con un `ActuatorUserDetailsService` que mantiene el usuario y el
   hash BCrypt en memoria. Las variables
   `ACTUATOR_USERNAME` y `ACTUATOR_PASSWORD` son obligatorias; se pueden
   configurar en `app/.env`, que debe protegerse porque contiene la contraseña
   en texto plano.
2. **Aplicación:** cubre las demás rutas y permite sin autenticación únicamente
   `POST /api/trainees`, `POST /api/trainers` y el endpoint de login. Las
   demás solicitudes requieren JWT Bearer.

Spring Security utiliza la primera cadena que coincide con la solicitud. La
cadena de aplicación cubre las rutas que no coinciden con Actuator. El endpoint
de login es `POST /api/login`.

## CORS

La cadena de aplicación aplica CORS a `/api/**`. Por defecto no se permite
ningún origen externo; `CORS_ALLOWED_ORIGINS` acepta orígenes separados por
comas cuando exista un frontend. Se permiten GET, POST, PUT, PATCH, DELETE y
OPTIONS, además de los encabezados `Authorization`, `Content-Type` y `Accept`.
El encabezado `Location` queda accesible al navegador. No se habilitan
credenciales CORS basadas en cookies y Actuator mantiene su cadena independiente.
Los preflight se procesan antes de la autenticación; las solicitudes reales
siguen sujetas a las reglas de acceso.

## Autenticación de la API

1. En el registro público se crea el perfil y se devuelven las credenciales
   generadas. El registro no emite JWT; la respuesta requiere HTTPS fuera del
   entorno local.
2. En un login posterior, el controlador recibe usuario y contraseña y delega
   la autenticación en `AuthenticationManager`.
3. Un `AuthenticationProvider` adaptado utiliza la lógica de
   `AuthenticationService` y aplica la protección contra fuerza bruta. Si la
   autenticación tiene éxito, se emite un JWT.
4. Se usará Nimbus JOSE + JWT para firmar y verificar los tokens; la aplicación
   no implementará manualmente operaciones criptográficas. No se usará Spring
   Security Resource Server: la validación del Bearer se integrará mediante un
   filtro propio basado en `OncePerRequestFilter`.
5. El bean `JwtService` firma y verifica tokens mediante Nimbus. En cada
   solicitud protegida, el filtro le delega la validación de firma, algoritmo,
   expiración, vigencia, identidad y `jti`. Después comprueba la revocación
   antes de establecer la identidad y los datos verificados en el contexto de
   seguridad.

La cadena de API será sin estado y usará Bearer en el encabezado, no cookies.
El filtro requiere `SECURITY_JWT_SECRET`, codificada en Base64 y con al menos
256 bits. `security.jwt.secret` toma su valor de esa variable, que puede
definirse en el entorno o en `app/.env` como `SECURITY_JWT_SECRET=valor`.
El archivo se importa desde el directorio de trabajo de la aplicación y está
excluido de Git. No se incluye una clave predeterminada: si falta, el arranque
falla. `JWT_LIFETIME` configura la duración del token en formato ISO-8601;
por defecto es `PT15M` (15 minutos). `POST /api/logout` registra el `jti` y la
expiración del token actual. Las entradas expiradas se eliminan cada hora,
empezando una hora después del arranque. El manejo de peticiones simultáneas
para el mismo token aún está pendiente.

Actualmente, `POST /api/login` recibe las credenciales en el cuerpo y las
valida mediante `AuthenticationManager`, el proveedor de la API y
`AuthenticationService`. Si son válidas y la cuenta no está bloqueada,
devuelve el JWT en el cuerpo como texto; su `sub` contiene el ID del usuario.
`LoginAttemptService` actualiza el estado de intentos mediante el DAO. El
tercer fallo bloquea el login durante cinco minutos; después de ese tiempo o
de un login exitoso se reinician los intentos.

## Transición desde el mecanismo actual

- `RequestFilter` está deprecado y ya no se registra: sus funciones de logging
  HTTP y de identificación de transacciones también se retiraron por ahora.
- El aspecto local verifica el contexto de Spring Security en lugar de volver a
  comprobar contraseñas. Se conserva solo en el perfil `local`.
- Los controladores y la facade ya no transportan la contraseña en cada llamada.
