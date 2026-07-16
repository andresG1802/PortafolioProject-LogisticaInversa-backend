# Logística Inversa — Backend

Backend de microservicios para la gestión de devoluciones (logística inversa), construido con **Spring Boot 3** + **Spring Cloud** (Netflix Eureka + Spring Cloud Gateway).

## Arquitectura

| Servicio                | Puerto | Rol                                                              |
|--------------------------|:------:|-------------------------------------------------------------------|
| `eureka-server`          | 8761   | Service discovery (registro de todos los microservicios)          |
| `api-gateway`            | 8080   | Punto de entrada único, enrutamiento + filtro de autenticación JWT |
| `auth-service`           | 8081   | Registro, login y validación de usuarios                          |
| `return-service`         | 8082   | Solicitudes de devolución                                         |
| `warehouse-service`      | 8083   | Recepción e inspección de paquetes en almacén                     |
| `notification-service`   | 8084   | Envío de notificaciones (email)                                   |

Cada servicio de negocio tiene su propia base de datos PostgreSQL independiente (`auth_db`, `return_db`, `warehouse_db`, `notification_db`).

Todo el tráfico del frontend pasa por el **API Gateway** (`http://localhost:8080`), que enruta `/api/auth/**`, `/api/returns/**`, `/api/warehouse/**` y `/api/notifications/**` hacia el microservicio correspondiente.

## Requisitos previos

- **Java 17** (JDK)
- **Maven 3.9+** (no se incluye wrapper `mvnw`, se necesita `mvn` instalado)
- **Docker** y **Docker Compose** (para las bases de datos, o para levantar todo el stack containerizado)

## Configuración

Copiá el archivo de variables de entorno de ejemplo:

```bash
cp .env.example .env
```

Variables disponibles (todas tienen un valor por defecto, así que `.env` es opcional para levantar el proyecto localmente):

| Variable      | Descripción                                    | Default                                                       |
|---------------|-------------------------------------------------|----------------------------------------------------------------|
| `JWT_SECRET`  | Clave secreta para firmar los tokens JWT         | `logistica-inversa-secret-key-2024-super-secure-min-256bits`  |
| `MAIL_HOST`   | Host SMTP para `notification-service`            | `smtp.gmail.com`                                              |
| `MAIL_PORT`   | Puerto SMTP                                      | `587`                                                          |
| `MAIL_USER`   | Usuario/email SMTP                               | `noreply@logistica.com`                                       |
| `MAIL_PASS`   | Contraseña/app-password SMTP                     | *(vacío)*                                                     |

> Si no configurás credenciales de mail reales, todo el sistema funciona igual; simplemente el envío de emails de notificación fallará silenciosamente en los logs.

## Opción A — Levantar todo con Docker Compose (la más simple)

Levanta las 4 bases de datos y los 6 microservicios, todos containerizados:

```bash
docker-compose up -d --build
```

Esto puede tardar unos minutos la primera vez (build de las imágenes + arranque en orden gracias a los `healthcheck`/`depends_on`).

Verificá que todo esté arriba:

- Eureka Dashboard: http://localhost:8761 (usuario `eureka` / password `eureka-pass`) — deberías ver los 5 servicios registrados (`API-GATEWAY`, `AUTH-SERVICE`, `RETURN-SERVICE`, `WAREHOUSE-SERVICE`, `NOTIFICATION-SERVICE`).
- API Gateway: `curl http://localhost:8080/actuator/health`

Para bajar todo:

```bash
docker-compose down        # detiene y elimina los contenedores
docker-compose down -v     # además borra los volúmenes (datos de las BD)
```

## Opción B — Desarrollo local (bases de datos en Docker, servicios con Maven)

Esta es la forma recomendada mientras se desarrolla, porque permite recompilar y reiniciar un solo servicio rápido sin rebuildear imágenes Docker.

**1. Levantar solo las bases de datos:**

```bash
docker-compose up -d postgres-auth postgres-return postgres-warehouse postgres-notification
```

**2. Compilar todo el proyecto (multi-módulo Maven) una vez:**

```bash
mvn clean install -DskipTests
```

**3. Levantar los servicios, cada uno en su propia terminal, en este orden:**

Primero el servidor de descubrimiento (los demás lo necesitan para registrarse):

```bash
cd eureka-server
mvn spring-boot:run
```

Esperá a que esté arriba (http://localhost:8761 debe responder), y luego en terminales separadas iniciá el resto (el orden entre ellos no importa):

```bash
cd auth-service          && mvn spring-boot:run
cd return-service        && mvn spring-boot:run
cd warehouse-service      && mvn spring-boot:run
cd notification-service  && mvn spring-boot:run
cd api-gateway           && mvn spring-boot:run
```

Cada servicio se conecta por defecto a `localhost` con los mismos puertos que expone `docker-compose.yml` para las bases de datos (5433–5436) y a Eureka en `localhost:8761`, así que no hace falta exportar ninguna variable de entorno extra para este modo.

> Tip: también podés correr cada `*Application.java` directamente desde tu IDE (IntelliJ/VS Code) en vez de `mvn spring-boot:run` — es equivalente y más cómodo para debug.

## Verificar que todo funciona

Con todo arriba (por cualquiera de las dos opciones):

```bash
# Registrar un usuario de prueba a través del gateway
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Ana","lastName":"Pérez","email":"ana@test.com","phone":"123456789","password":"12345678","role":"CUSTOMER"}'
```

Si responde con un token JWT, el flujo `frontend → gateway → auth-service → postgres` está funcionando de punta a punta.

## Cómo crear un nuevo microservicio

El proyecto es un **reactor Maven multi-módulo**: la raíz (`pom.xml`) solo declara los módulos y gestiona versiones compartidas (Spring Boot, Spring Cloud, JWT, Lombok, MapStruct); cada microservicio es un módulo independiente con su propio `pom.xml`, su propio `application.yml` y, si necesita persistencia, su propia base de datos.

Tomá `warehouse-service` o `notification-service` como plantilla — son los más simples. Pasos para agregar uno nuevo (ejemplo: `shipping-service`):

**1. Crear la carpeta y estructura del módulo**

```
shipping-service/
├── Dockerfile
├── pom.xml
└── src/main/
    ├── java/com/logistica/shipping/
    │   └── ShippingServiceApplication.java
    └── resources/
        └── application.yml
```

**2. `pom.xml` del módulo** — hereda del padre y declara solo las dependencias que necesita (no lleva `<version>` porque ya la fija el BOM de `spring-boot-starter-parent` / `spring-cloud-dependencies` del padre):

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.logistica</groupId>
        <artifactId>logistica-inversa</artifactId>
        <version>1.0.0</version>
    </parent>

    <artifactId>shipping-service</artifactId>
    <name>Shipping Service</name>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
        </dependency>
        <!-- Solo si este servicio necesita llamar a otro microservicio -->
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-openfeign</artifactId>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

**3. Clase principal** — `@EnableDiscoveryClient` es lo que hace que se registre en Eureka; agregá `@EnableFeignClients` solo si vas a llamar a otro microservicio (como hace `warehouse-service` con `return-service`):

```java
package com.logistica.shipping;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class ShippingServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ShippingServiceApplication.class, args);
    }
}
```

**4. `application.yml`** — elegí un puerto libre (el siguiente disponible es `8085`) y seguí el mismo patrón de variables de entorno con default que usan los demás servicios, para que funcione tanto en Docker como en local sin configuración extra:

```yaml
server:
  port: 8085

spring:
  application:
    name: shipping-service   # este nombre es el que usan Eureka, el gateway (lb://shipping-service) y los @FeignClient
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5437}/${DB_NAME:shipping_db}
    username: ${DB_USER:shipping_user}
    password: ${DB_PASS:shipping_pass}
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: update
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect

eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_URI:http://eureka:eureka-pass@localhost:8761/eureka}
    register-with-eureka: true
    fetch-registry: true
  instance:
    prefer-ip-address: true

management:
  endpoints:
    web:
      exposure:
        include: health,info
```

**5. `Dockerfile`** — es idéntico en todos los servicios, solo cambia el puerto de `EXPOSE`:

```dockerfile
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN apk add --no-cache maven && mvn package -DskipTests --no-transfer-progress

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**6. Registrar el módulo en el `pom.xml` raíz** para que el reactor lo compile:

```xml
<modules>
    <module>eureka-server</module>
    <module>api-gateway</module>
    <module>auth-service</module>
    <module>return-service</module>
    <module>warehouse-service</module>
    <module>notification-service</module>
    <module>shipping-service</module>  <!-- nuevo -->
</modules>
```

**7. (Si tiene base de datos propia) agregarla a `docker-compose.yml`**, siguiendo el patrón de las otras (`postgres-shipping`, puerto host libre, ej. `5437:5432`), y agregar el servicio en sí junto con sus `environment` y `depends_on` (mismo patrón que `warehouse-service` en el archivo).

**8. Exponerlo a través del API Gateway** (si el frontend necesita llamarlo) agregando una ruta nueva en `api-gateway/src/main/resources/application.yml`:

```yaml
        - id: shipping-service
          uri: lb://shipping-service
          predicates:
            - Path=/api/shipping/**
          filters:
            - StripPrefix=1
            - AuthenticationFilter   # quitá esta línea si la ruta debe ser pública
```

**9. Compilar y levantarlo:**

```bash
mvn clean install -DskipTests          # desde la raíz, para que el reactor detecte el módulo nuevo
cd shipping-service
mvn spring-boot:run
```

Con Eureka arriba, verificá en http://localhost:8761 que aparezca `SHIPPING-SERVICE` como registrado (usa el valor de `spring.application.name` en mayúsculas).

## Cómo agregarle dependencias a un microservicio

Como es un proyecto Maven multi-módulo, las dependencias se agregan en el `pom.xml` **del módulo específico** (`auth-service/pom.xml`, `return-service/pom.xml`, etc.), no en el `pom.xml` raíz — salvo que sea algo que **todos** los servicios vayan a compartir, en cuyo caso conviene fijar la versión una sola vez en el `<dependencyManagement>` del padre.

**1. Buscá la dependencia** en [mvnrepository.com](https://mvnrepository.com) o la documentación oficial de la librería, y copiá su `groupId` / `artifactId` (y `version`, solo si hace falta — ver el punto 2).

**2. Agregala al `<dependencies>` del `pom.xml` del módulo correspondiente:**

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

> El proyecto hereda de `spring-boot-starter-parent` y del BOM `spring-cloud-dependencies` (ver `pom.xml` raíz), así que para cualquier `spring-boot-starter-*` o dependencia de Spring Cloud **no hace falta poner `<version>`** — ya está resuelta por esos BOMs. Solo agregá `<version>` explícita para librerías que no sean de Spring (por ejemplo, si agregás una librería de terceros como `commons-csv` o un SDK de AWS).

**3. Descargá/resolvé la dependencia:**

```bash
mvn clean install -DskipTests     # desde la raíz del proyecto
```

o, si solo querés resolver dependencias de ese módulo sin recompilar todo:

```bash
cd shipping-service
mvn dependency:resolve
```

Si trabajás desde un IDE (IntelliJ, VS Code con el Java Extension Pack), después de editar el `pom.xml` alcanza con disparar el "reload"/"reimport" del proyecto Maven (en IntelliJ: ícono de Maven → *Reload All Maven Projects*) para que el IDE también vea la nueva dependencia.

**4. Si la dependencia es para llamar a otro microservicio** (en vez de una librería), el patrón del proyecto es usar **OpenFeign** en lugar de `RestTemplate`/`WebClient` manual:

- Agregá `spring-cloud-starter-openfeign` al `pom.xml`.
- Agregá `@EnableFeignClients` a la clase `*Application.java`.
- Creá una interfaz de cliente como la de `warehouse-service` (llama a `return-service`):

```java
@FeignClient(name = "return-service")   // debe matchear el spring.application.name del otro servicio
public interface ReturnServiceClient {
    @PatchMapping("/returns/{id}/status")
    void updateReturnStatus(@PathVariable("id") String returnId, @RequestBody Map<String, Object> statusUpdate);
}
```

Feign resuelve `return-service` contra Eureka automáticamente (usa el balanceador de carga de Spring Cloud), no hace falta hardcodear ninguna URL.

## Notas

- Las tablas de cada base de datos se crean automáticamente al arrancar (`spring.jpa.hibernate.ddl-auto: update`), no hace falta correr migraciones a mano.
- No hay datos semilla: el primer usuario se crea desde el endpoint/pantalla de registro.
- Para detener servicios corridos con `mvn spring-boot:run`, simplemente `Ctrl+C` en cada terminal.
