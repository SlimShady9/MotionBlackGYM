# MotionBlackGYM

## Ejecutar la API

Se requiere Java 25. Para iniciar con almacenamiento en memoria:

```sh
SPRING_PROFILES_ACTIVE=in-memory ./gradlew :app:run
```

La API escucha en `http://localhost:8080/api`. El puerto puede cambiarse con
`JAVA_TOOL_OPTIONS=-Dserver.port=8081`. En el perfil `dba` se necesita
PostgreSQL y la configuracion de `app/src/main/resources/application.properties`;
defina `POSTGRES_PASSWORD` en el entorno y cargue el catalogo con
`app/src/main/resources/db/training-type-data.sql` en una base preparada.
No ejecute el script dos veces sin comprobar antes los datos existentes.

El servidor embebido utiliza HTTP. **HTTP Basic envia credenciales en cada
solicitud**: para uso fuera de una maquina local configure HTTPS mediante un
proxy inverso confiable; no envie credenciales por una red sin cifrar.
Registrar un trainee o trainer es publico. Los demas endpoints requieren
`Authorization: Basic ...`. La autenticacion no implementa autorizacion por
propietario ni por rol, por lo que un usuario autenticado puede operar sobre
otros perfiles.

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
pruebas unitarias y de integracion. Para las pruebas opcionales con PostgreSQL,
configure la base y ejecute con `DB_INTEGRATION_TESTS=true`.
