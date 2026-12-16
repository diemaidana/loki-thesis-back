# loki-thesis — Backend

API REST de Loki, una web de compra-venta, con posibilidades de "regateo" por productos.


## Stack
Java 21 · Spring Boot 4 · Spring Security (JWT) · JPA/Hibernate · PostgreSQL · MapStruct · Cloudinary · Mercado Pago

## Cómo levantarlo
1. Copiar `.env.example` a `.env` y completar las variables.
2. `docker compose up -d` (base de datos)
3. `./mvnw spring-boot:run`
4. `http://localhost:8080`.

## Documentación de la API
| Módulo | Documento |
|---|---|
| Usuario y autenticación | [docs/README-usuario-auth.md](docs/README-usuario-auth.md) |
| Productos | _pendiente_ |
| Ofertas | _pendiente_ |
| Carrito y órdenes | _pendiente_ |

## Formato de errores
Todas las respuestas de error usan ProblemDetail. Ver [Formato de errores](docs/README-usuario-auth.md#formato-de-errores).