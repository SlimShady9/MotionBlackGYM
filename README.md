# MotionBlackGYM

## Ejecutar la API

Se requiere Java 25. Para iniciar con almacenamiento en memoria (perfil
`local`, predeterminado):

```sh
./gradlew :app:bootRun
```

El perfil `dev` utiliza H2 en memoria, carga el catalogo inicial y pierde sus
datos al detener la aplicacion: `SPRING_PROFILES_ACTIVE=dev ./gradlew :app:bootRun`.

El perfil `prod` requiere PostgreSQL: defina `POSTGRES_PASSWORD` y, si es
necesario, `POSTGRES_URL` y `POSTGRES_USER`, y ejecute
`SPRING_PROFILES_ACTIVE=prod ./gradlew :app:bootRun`. Los perfiles `dev` y
`prod` cargan los tipos faltantes de
`app/src/main/resources/db/training-type-data.sql` al iniciar, sin modificar
tipos existentes. Si un ID requerido pertenece a otro tipo, el arranque falla
y se debe resolver el conflicto en la base.
Tambien puede definir esas variables en `app/.env`, usando el formato
`CLAVE=valor` de Java properties; el archivo se carga desde el directorio
de trabajo de la aplicacion y no debe incluirse en Git.
Defina `SECURITY_JWT_SECRET` como una clave aleatoria de al menos 32 bytes
codificada en Base64. Opcionalmente, `JWT_LIFETIME` define la duracion en formato
ISO-8601; por defecto es `PT15M`.
Defina tambien `ACTUATOR_USERNAME` y `ACTUATOR_PASSWORD` como credenciales
tecnicas distintas de los usuarios de la API. La contraseña se guarda como
BCrypt en memoria; proteja el archivo `.env`, pues contiene la contraseña en
texto plano.
Por defecto CORS no permite ningun origen distinto al de la API. Cuando haya
un frontend, configure `CORS_ALLOWED_ORIGINS` con sus origenes exactos,
separados por comas, por ejemplo `http://localhost:3000`. CORS se aplica a
`/api/**`, no habilita cookies y no reemplaza la autenticacion.
La configuracion JPA actual actualiza el esquema al iniciar, tambien en `prod`;
revise esta politica antes de usar una base de produccion.

La API escucha en `http://localhost:8080/api`. El puerto puede cambiarse con
`JAVA_TOOL_OPTIONS=-Dserver.port=8081`.

El servidor embebido utiliza HTTP: para uso fuera de una maquina local configure
HTTPS mediante un proxy inverso confiable; no envie credenciales ni tokens por
una red sin cifrar. Registrar un trainee o trainer y `POST /api/login` son
publicos. El registro devuelve las credenciales generadas; el login recibe
usuario y contraseña y devuelve un JWT como texto. Las demas rutas fuera de
Actuator requieren `Authorization: Bearer ...`. A excepcion
del cambio de contraseña, no se implementa autorizacion por propietario ni por
rol, por lo que un usuario autenticado puede operar sobre otros perfiles.
Tras tres intentos fallidos, el login de la cuenta se bloquea por cinco minutos;
los JWT emitidos previamente no se invalidan por el bloqueo. Los intentos de
usuarios inexistentes no tienen limite por cuenta. La seguridad esta en
transicion: `POST /api/logout` revoca el token actual, sin afectar a los otros
tokens del usuario. Las revocaciones expiradas se eliminan cada hora; aun falta
el manejo de solicitudes simultaneas de logout con el mismo token. En `local`,
las revocaciones se pierden al reiniciar y no se comparten entre instancias.

La autenticacion mediante `AuthenticationAspect` en la facade solo se aplica
con el perfil `local`. En `dev` y `prod`, las llamadas directas a la facade no
son autenticadas por el aspecto; el filtro HTTP sigue protegiendo `/api/*`.
Las metricas `gym.facade.authentication.attempts` y
`gym.facade.authentication.rejections` cuentan las validaciones del aspecto,
no las peticiones HTTP.

La metrica `gym.operations` cuenta llamadas a metodos publicos de controladores,
servicios y DAO gestionados por Spring, con etiquetas de capa, componente,
operacion y resultado. `success` significa que el metodo retorno sin lanzar
una excepcion; no garantiza el commit de una transaccion externa. `failure`
indica una excepcion propagada. No incluye llamadas internas al mismo objeto
ni errores HTTP anteriores al controlador, como validaciones o autenticacion.
Para controladores, la etiqueta `component` identifica `AuthenticationController`,
`TraineeController`, `TrainerController` o `TrainingController`.

El endpoint `/actuator/beans` muestra los beans registrados en el contexto de
Spring. Actuator requiere HTTP Basic mediante su cadena de seguridad; configure
credenciales tecnicas fuera del codigo y restrinja tambien su acceso mediante
una red o proxy seguro.

La especificacion OpenAPI esta en
[`app/src/main/resources/docs/openapi.yaml`](app/src/main/resources/docs/openapi.yaml)
y se sirve en `/api/docs/openapi.yaml` con autenticacion. El contrato es
estatico: se debe mantener sincronizado con los controladores. Las fechas
utilizan ISO 8601 con zona horaria; la duracion se expresa en milisegundos.
Los perfiles iniciales de ejemplo tienen hashes de marcador de posicion y no
son cuentas utilizables para iniciar sesion.

Para exploracion manual se puede importar
`app/postman/MotionBlackGYM.postman_collection.json` en Postman y completar
las variables de usuario y contraseña en el entorno local, sin compartirlas.

## Comprobaciones

```sh
./gradlew :app:check :app:jacocoTestReport
```

El informe HTML queda en `app/build/reports/jacoco/test/html/index.html` y la
verificacion exige un minimo de 80% de lineas en la suite completa, que incluye
pruebas unitarias y de integracion.
