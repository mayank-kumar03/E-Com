# E-Com backend

Spring Boot 3.5, Java 21, PostgreSQL. No login, no payments, no Docker.

## Run

1. Open `src/main/resources/application.properties` and fill in your database `url`, `username` and `password`.
   The database must exist; the tables and six sample products are created on the first start.
2. Start it:

```bash
mvn spring-boot:run
```

Then open `http://localhost:8081/api/products`, or `http://localhost:8081/swagger-ui.html` to try every endpoint.

**Do not push your password:** this repository is public. Instead of writing it into the file you can set
`SPRING_DATASOURCE_PASSWORD` in the environment.

## Deploy

```bash
mvn clean package                  # creates target/ecom-proj.jar
java -jar target/ecom-proj.jar     # on the server, needs Java 21
```

Set these on the server; they override `application.properties`:

| Variable | Example |
|----------|---------|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://db.example.com:5432/shop` (many cloud databases need `?sslmode=require` at the end) |
| `SPRING_DATASOURCE_USERNAME` | `shop` |
| `SPRING_DATASOURCE_PASSWORD` | |
| `APP_ADMIN_KEY` | optional: a long random text, needed to manage products and orders |
| `PORT` | optional: usually set by the hosting service; 8081 otherwise |

Health check: `/actuator/health`

## Endpoints

| Who | Endpoint |
|-----|----------|
| Existing React client | `GET /api/products`, `GET /api/product/{id}` |
| Catalog | `GET /api/v1/products` (`q`, `category`, `brand`, `minPrice`, `maxPrice`, `inStock`, `sort`, `page`, `size`), `GET /api/v1/products/{id}`, `GET /api/v1/categories` |
| Cart, with the header `X-Cart-Token` | `POST /api/v1/cart` (gives the token), `GET /api/v1/cart`, `POST /api/v1/cart/items`, `PUT` and `DELETE /api/v1/cart/items/{variantId}` |
| Orders | `POST /api/v1/orders` (with `X-Cart-Token`), `GET /api/v1/orders/{orderNumber}`, `POST /api/v1/orders/{orderNumber}/cancel` |
| Admin, with the header `X-Admin-Key` | `/api/v1/admin/products`, `/variants`, `/categories`, `/orders` |

Order status: `PLACED`, `PACKED`, `SHIPPED`, `DELIVERED`; `PLACED` and `PACKED` orders can be `CANCELLED`, which puts the
stock back.

```bash
B=http://localhost:8081/api/v1; J='Content-Type: application/json'
C=$(curl -s -X POST $B/cart | jq -r .cartToken)
curl -s -X POST $B/cart/items -H "$J" -H "X-Cart-Token: $C" -d '{"variantId":1,"quantity":2}' | jq
curl -s -X POST $B/orders -H "$J" -H "X-Cart-Token: $C" -d '{"email":"asha@example.com",
  "shippingAddress":{"name":"Asha Rao","line1":"1 MG Road","city":"Pune","postalCode":"411001","country":"IN"}}' | jq
curl -s $B/admin/orders -H "X-Admin-Key: $APP_ADMIN_KEY" | jq
```

## Tests

`mvn test` runs the unit tests. To also test the whole application, point it at an **empty throwaway** database first:

```bash
export TEST_DB_URL=jdbc:postgresql://localhost:5432/ecom_test TEST_DB_USERNAME=postgres TEST_DB_PASSWORD=...
```

## Good to know

- Without logins, the admin key is the only thing between the internet and your prices and customers' addresses. Leave it
  empty to keep the admin endpoints switched off.
- Anybody can place an order, and orders take stock. Cancel fake ones to get the stock back.
- Change the tables only by adding a new file such as `V3__add_something.sql` in `db/migration`, never by editing an old one.
