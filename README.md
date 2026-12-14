# Explore With Me

Публичный HTTP API доступен через Gateway на порту 8080. [Спецификация основного API](ewm-main-service-spec.json), [спецификация статистики](ewm-stats-service-spec.json), [Postman-коллекция комментариев](postman/feature.json).

## Архитектура

| Сервис | Ответственность и данные |
| --- | --- |
| `event-service` | События, категории и подборки. Таблицы в схеме `public` базы `ewm`. |
| `user-service` | Пользователи. Схема `users`. |
| `request-service` | Заявки на участие, подтверждение и отмена. Схема `requests`. |
| `comment-service` | Комментарии и их модерация. Схема `comments`. |
| `stats-server` | Просмотры. Отдельная база `stats`. |

Каждый сервис владеет своими таблицами. В Docker Compose четыре бизнес-сервиса используют отдельные схемы одного PostgreSQL. Связи между сервисами хранятся как идентификаторы. Имена инициаторов и авторов сохраняются вместе с записями, поэтому при чтении страниц запросы к пользователям не нужны.

Eureka на порту 8761 регистрирует приложения. OpenFeign находит экземпляры по имени в Eureka. Config Server отдаёт конфигурации из [конфигурационного каталога](infra/config-server/src/main/resources/config). Gateway выбирает сервис по исходному пути API. Публичных маршрутов для внутренних методов нет.

## Внутренний API

| Сервис | Метод и путь | Назначение |
| --- | --- | --- |
| Пользователи | `GET /internal/users/{id}` | ID и имя пользователя. Используется при создании событий и комментариев и при проверке заявителя. |
| События | `GET /internal/events/{id}` | ID инициатора, состояние, лимит и признак модерации заявок. |
| Заявки | `POST /internal/requests/confirmed-counts` | Массив ID событий → карта подтверждённых заявок. Отсутствующий ID означает ноль. |
| События | `GET /internal/events/initiators/{id}/exists` | Проверка перед удалением пользователя. |
| Заявки | `GET /internal/requests/requesters/{id}/exists` | Проверка перед удалением пользователя. |
| Комментарии | `GET /internal/comments/authors/{id}/exists` | Проверка перед удалением пользователя. |

Для списка событий счётчики заявок и просмотры загружаются пакетно. При сбое внешнего запроса счётчики принимают значение 0. Для запросов счётчиков заявок настроены Retry и Circuit Breaker. Операции, которым необходимы данные недоступного сервиса, возвращают 503. Gateway продолжает маршрутизировать запросы к работающим сервисам.

## Запуск

Нужны JDK 21, Maven и Docker Compose. Из корня проекта:

```bash
mvn clean verify -P check
docker compose up --build --wait --wait-timeout 180
curl http://localhost:8080/events
```

При переносе с первого этапа остановите приложение и сделайте резервную копию базы `ewm`. Перед первым запуском новых сервисов выполните [SQL-миграцию](migration/stage-2.sql) от имени владельца таблиц. Она переносит таблицы, сохраняет ID и заполняет имена в существующих записях. Для пустой БД этот шаг можно пропустить. Если база работает в текущем Docker Compose, запустите только `main-db` и передайте SQL в `psql`:

```powershell
docker compose up -d --wait main-db
Get-Content -Raw migration/stage-2.sql | docker compose exec -T main-db sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

GitHub Actions запускает Maven, репозиторные [Postman-проверки основных маршрутов и статистики](postman/gateway-api.json) и коллекцию комментариев через Gateway и проверяет чтение событий после остановки остальных бизнес-сервисов и статистики. Проверить чтение вручную можно командой `curl http://localhost:8080/events` после `docker compose stop request-service comment-service user-service stats-server`. Для проверки через HTTP оставьте Gateway и базу событий запущенными.
