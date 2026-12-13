# Product Catalogue - Spring Boot CRUD

## Run the app

Needs Java 17+.

```bash
cd "Assignement 1 - Product Catalogue  with Spring Boot CRUD"
./mvnw spring-boot:run
```

On Windows use `mvnw.cmd spring-boot:run`.

The API runs on http://localhost:8080. Swagger UI: http://localhost:8080/swagger-ui.html

Or with Docker:

```bash
docker build -t product-catalogue .
docker run -p 8080:8080 product-catalogue
```

## Run the tests

```bash
./mvnw test
```

## Sample requests

Create a product:

```bash
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Gaming Laptop","description":"16GB RAM","price":1299.99,"quantity":5,"category":"Electronics"}'
```

List with filter, search, paging and sorting:

```bash
curl "http://localhost:8080/api/products?category=electronics&name=lap&page=0&size=10&sort=price,desc"
```

Get by id:

```bash
curl http://localhost:8080/api/products/1
```

Update:

```bash
curl -X PUT http://localhost:8080/api/products/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Gaming Laptop","description":"32GB RAM","price":1399.00,"quantity":3,"category":"Electronics"}'
```

Delete:

```bash
curl -X DELETE http://localhost:8080/api/products/1
```
