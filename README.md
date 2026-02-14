# Bank Cards Management System

Backend-приложение на Java (Spring Boot) для управления жизненным циклом банковских карт, проведения переводов и администрирования пользователей.

---

## 🛠 Технологический стек

- **Java 17 / Spring Boot 3.x**
- **Database:** PostgreSQL
- **Security:** Spring Security + JWT (HS256)
- **Migrations:** Liquibase
- **Documentation:** OpenAPI (Swagger)
- **Containerization:** Docker, Docker Compose
- **Testing:** JUnit 5, Mockito, MockMvc

---

## 🛡 Безопасность и архитектура

- **Шифрование данных:** номера карт шифруются алгоритмом AES-256 перед сохранением в БД.
- **Маскирование:** API возвращает номера карт в формате `**** **** **** 1234`.
- **Защита от дедлоков:** транзакции переводов используют детерминированную блокировку ресурсов (сортировка по ID).
- **RBAC:** ролевая модель доступа (ADMIN/USER) реализована на уровне Spring Security.
- **Валидация:** глобальная обработка исключений с возвратом типизированных ошибок и корректных HTTP-статусов.

---

## 📋 Функциональные возможности

### Для пользователя (USER)

- Просмотр списка своих карт (с поиском, фильтрацией по статусу и пагинацией).
- Переводы между своими активными картами.
- Запрос на блокировку карты (`BLOCK_REQUESTED`).
- Просмотр баланса и истории операций.

### Для администратора (ADMIN)

- Полный CRUD для карт и управление пользователями.
- Активация и окончательная блокировка карт.
- Просмотр ожидающих блокировки карт в системе.
- Пополнение баланса карт.

---

## 🚀 Инструкция по запуску

### 1. Настройка окружения

Создайте файл `.env` в корневом каталоге (на основе `.env.example`)


## 2. Запуск через Docker Compose

Сборка приложения и запуск базы данных с автоматическим применением миграций Liquibase:

```bash
mvn clean package

# Запуск инфраструктуры
docker-compose up -d --build
```
## 3. Использование API
После запуска приложение будет доступно по адресу http://localhost:8080/api

- **Swagger UI:** [http://localhost:8080/api/swagger-ui/index.html](http://localhost:8080/api/swagger-ui/index.html)
- **OpenAPI Spec:** `docs/openapi.yaml`

Тестовые учетные данные:

```bash
Admin: admin / admin123

User: user / admin123
```

**Запуск тестов:**

```bash
mvn test
```
📂 Структура проекта

- `src/main/java/.../controller` — REST-контроллеры (Admin/User API)
- `src/main/java/.../service` — бизнес-логика и транзакции
- `src/main/java/.../security` — JWT фильтры и конфигурация доступа
- `src/main/java/.../exception` — кастомные исключения и GlobalExceptionHandler
- `src/main/resources/db/migration` — миграции Liquibase