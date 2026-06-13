# Order Processing — микросервис обработки заказов

Вступительное задание для практики. Микросервис принимает заказы по REST API, хранит их
в PostgreSQL, при создании заказа публикует событие в RabbitMQ, а обработчик асинхронно
переводит заказ в статус `PROCESSING`.

## Технологии

- Java 21, Spring Boot 3.5.7, Gradle (Kotlin DSL)
- Spring Web, Spring Data JPA, Bean Validation
- PostgreSQL + Flyway (миграции схемы)
- RabbitMQ (Spring AMQP)
- Springdoc OpenAPI (Swagger UI)
- Spring Boot Actuator + Micrometer (метрики, Prometheus)
- Thymeleaf (веб-интерфейс)
- JUnit 5, Mockito, MockMvc, Testcontainers (тесты)

## Модель данных

- **Order**: `id` (UUID), `customerName`, `orderDate`, `status`
  (`CREATED`, `PROCESSING`, `COMPLETED`, `CANCELED`), список позиций `@OneToMany`.
- **OrderItem**: `id` (Long), `productName`, `quantity`, `price` (BigDecimal).

Схема создаётся миграцией Flyway (`src/main/resources/db/migration/V1__init.sql`),
`spring.jpa.hibernate.ddl-auto=validate`.

## Запуск

### 1. Поднять инфраструктуру (PostgreSQL + RabbitMQ)

```bash
docker compose up -d
```

| Сервис     | Порт            | Доступ                              |
|------------|-----------------|-------------------------------------|
| PostgreSQL | 5432            | `order_processing` / postgres / postgres |
| RabbitMQ   | 5672            | guest / guest                       |
| RabbitMQ UI| 15672           | http://localhost:15672              |

### 2. Запустить приложение

```bash
./gradlew bootRun
```

Приложение стартует на `http://localhost:8080`.


## REST API

| Метод | Путь                          | Описание                                              |
|-------|-------------------------------|-------------------------------------------------------|
| POST  | `/api/orders`                 | Создать заказ → `201 Created`                          |
| GET   | `/api/orders`                 | Список с фильтром `status`, пагинацией и сортировкой   |
| GET   | `/api/orders/{id}`            | Получить заказ → `200` / `404`                         |
| PUT   | `/api/orders/{id}/status`     | Изменить статус заказа                                 |
| GET   | `/api/orders/totals`          | Суммы заказов, сгруппированные по клиенту             |

Ошибки возвращаются в формате RFC 7807 (`application/problem+json`) через
глобальный `@RestControllerAdvice`.

### Примеры curl

Создать заказ:

```bash
curl -i -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
        "customerName": "Иван",
        "items": [
          { "productName": "Книга", "quantity": 2, "price": 15.50 },
          { "productName": "Ручка", "quantity": 3, "price": 2.00 }
        ]
      }'
```

Список заказов (фильтр + пагинация + сортировка):

```bash
curl "http://localhost:8080/api/orders?status=CREATED&page=0&size=10&sort=orderDate,desc"
```

Получить заказ по id:

```bash
curl http://localhost:8080/api/orders/{id}
```

Изменить статус:

```bash
curl -X PUT http://localhost:8080/api/orders/{id}/status \
  -H "Content-Type: application/json" \
  -d '{ "status": "PROCESSING" }'
```

Суммы по клиентам (агрегирующий запрос `SUM(price * quantity)` с `JOIN` и `GROUP BY`):

```bash
curl http://localhost:8080/api/orders/totals
```

## Обмен сообщениями (RabbitMQ)

При создании заказа сервис публикует JSON-сообщение в exchange `order.exchange`
с routing key `order.created` (поля `orderId`, `customerName`, `totalAmount`).
Публикация выполняется после коммита транзакции,
чтобы потребитель гарантированно нашёл заказ в БД.

Потребитель (`@RabbitListener` на очереди `order.created.queue`) при получении сообщения
переводит заказ из `CREATED` в `PROCESSING`.


## Описание решения

- Слои: `controller` (REST + веб), `service` (бизнес-логика, транзакции, метрики, события),
  `repository` (Spring Data JPA + кастомный JPQL-запрос), `entity`, `dto`, `mapper`
  (MapStruct), `messaging` (RabbitMQ), `config`, `exception`, `web` (формы Thymeleaf).
- Наружу отдаются DTO, сущности не покидают сервисный слой;
- Поле `totalAmount` вычисляется в маппере (`SUM(price * quantity)` по позициям).
- Веб-интерфейс на Thymeleaf (`/web/orders`) использует тот же `OrderService`:
  список с фильтром и пагинацией, форма создания, карточка заказа со сменой статуса.
