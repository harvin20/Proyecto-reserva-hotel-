# Reserva-Hoteles

Proyecto final individual: API REST para habitaciones y reservaciones.
Primera etapa, 24 de noviembre de 2026: estructura, modelo y configuracion de persistencia.

## Requisitos

- JDK 21 o superior (probado con Temurin 25).
- IntelliJ IDEA y acceso a Internet para descargar las dependencias iniciales.
- Maven Wrapper incluido: no hace falta instalar Maven por separado.
- Spring Boot 3.5.16, Spring Web, Spring Data JPA y Bean Validation.

## Abrir en IntelliJ

1. Abrir el archivo `pom.xml` de esta carpeta como proyecto Maven, o usar **Add as Maven Project** si la carpeta ya esta abierta.
2. Esperar la sincronizacion de Maven y seleccionar el JDK instalado (Temurin 25) como Project SDK.
3. Ejecutar el metodo `main` de `com.reservahoteles.ReservaHotelesApplication`.
4. Abrir <http://localhost:8080/api/estado>. Debe devolver un JSON con `estado: OK` y `aplicacion: Reserva-Hoteles`.

El ejemplo `src/Main.java` de IntelliJ fue sustituido por la aplicacion Spring Boot.
La configuracion personal de IntelliJ permanece local y no se versiona.

## Ejecutar desde PowerShell

Desde esta carpeta:

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

Tambien se puede ejecutar el JAR despues de compilar:

```powershell
java -jar target/reserva-hoteles-0.0.1-SNAPSHOT.jar
```

Por defecto se activa `local`, con H2 en memoria y modo de compatibilidad PostgreSQL.
No requiere pgAdmin ni contrasenas. Las tablas se crean al arrancar y los datos
se pierden al detener la aplicacion. Solo escucha en la computadora local.
H2 permite verificar el modelo hoy; no sustituye la prueba real con PostgreSQL.

## Modelo maestro-detalle

```text
Reservacion (1) ---- (N) DetalleReservacion (N) ---- (1) Habitacion
```

- **Habitacion**: numero unico, tipo, capacidad, tarifa por noche y activa.
- **Reservacion (maestro)**: nombre y correo del huesped, entrada, salida y estado.
- **DetalleReservacion**: habitacion, numero de huespedes y copia de su tarifa al reservar.
- Una reservacion puede incluir varias habitaciones. Cada habitacion aparece una sola vez por reservacion.
- `Reservacion.detalles` usa `CascadeType.ALL` y `orphanRemoval = true`.
  `agregarDetalle` mantiene ambos lados de la relacion. Guardar el maestro guarda sus detalles.
- Las habitaciones se crean previamente. El detalle no propaga eliminaciones a ellas.
- Los importes usan `BigDecimal`; los identificadores y valores numericos requeridos usan objetos con validaciones.
- La salida debe ser posterior a la entrada. Las fechas aplican a todas las habitaciones de la reservacion.

Las entidades no se exponen como JSON. En la etapa CRUD se agregaran DTOs, servicios
transaccionales, controladores y manejo centralizado de errores. Tambien se validaran
reservaciones sin detalles, capacidad, habitaciones activas, disponibilidad por fechas,
duplicados y referencias inexistentes antes de persistir.

## PostgreSQL: siguiente etapa

Manana crear `reserva_hoteles` desde pgAdmin en el servidor PostgreSQL local.
pgAdmin es la herramienta de administracion; la aplicacion se conecta al servidor PostgreSQL.
No se guardan credenciales reales en el repositorio.

En **Run > Edit Configurations > Environment variables** de IntelliJ configurar:

```text
SPRING_PROFILES_ACTIVE=postgres
DB_URL=jdbc:postgresql://localhost:5432/reserva_hoteles
DB_USERNAME=TU_USUARIO
DB_PASSWORD=TU_CONTRASENA
```

Estos son marcadores: sustituirlos localmente. No publicar la configuracion personal.
El perfil `postgres` usa `ddl-auto=update` para el proyecto academico; crea o actualiza
tablas, pero no crea la base de datos. No ejecutar contra una base ajena al proyecto.

## Verificacion

`clean verify` ejecuta seis pruebas: arranque HTTP real, guardado en cascada de dos
detalles y tarifa historica, eliminacion en cascada sin borrar habitaciones,
eliminacion de un detalle huerfano, capacidad nula y fechas invalidas.
Las pruebas usan H2 temporal y transacciones aisladas; no acceden a PostgreSQL.
Se excluye Mockito de las dependencias de prueba: estas pruebas de integracion
usan componentes reales y no necesitan agentes de instrumentacion del JDK.

## Pendiente para la entrega

| Fecha | Trabajo | Mensaje de commit propuesto |
| --- | --- | --- |
| 24 de noviembre | Base y entidades | `Set up project structure and domain entities` |
| 25 de noviembre | PostgreSQL, CRUD y maestro-detalle | `Implement CRUD and cascading reservation persistence` |
| 27 de noviembre | Login, JWT, 401 y 403 | `Add JWT authentication and authorization` |
| 30 de noviembre | Swagger, ejemplos y pruebas completas | `Document API and verify protected endpoints` |

Hoy solo existe el endpoint de estado. JWT, Swagger y CRUD no estan implementados
todavia. La entrega final requiere cuatro commits reales en cuatro dias distintos,
mensajes en ingles y enlace al repositorio. Revision presencial: 1 de diciembre.
