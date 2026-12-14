# Repairdesk

REST API для управления заявками ремонтной мастерской.

## Технологии

- Java 25
- Spring Boot 4.0.0
- Spring MVC
- Maven
- JUnit Jupiter
- MockMvc
- GitHub Actions

Preview-функции Java не используются.

## Возможности

- Создание и получение заявок.
- Назначение мастеров.
- Управление статусами ремонта.
- Расчёт сроков ремонта по приоритету.
- Определение просроченных заявок.
- Фильтрация и сортировка очереди.
- Формирование отчёта о загрузке мастерской.
- Атомарная выгрузка отчёта в CSV.
- Защита от конкурентного назначения мастеров.

## Архитектура

Проект построен на основе Onion Architecture.

| Слой | Назначение |
|---|---|
| domain | Доменные модели и бизнес-правила |
| application | Прикладные сервисы и интерфейсы репозиториев |
| infrastructure/persistence | Хранение данных в памяти |
| infrastructure/web | REST API, DTO, mapper и обработка ошибок |
| infrastructure/config | Spring-конфигурация и настройки YAML |
| infrastructure/files | Выгрузка CSV |

Внутренние слои domain и application не зависят от Spring.

Зависимости внедряются через конструкторы и методы @Bean.

Для хранения заявок используется ConcurrentHashMap.
Идентификаторы генерируются через AtomicLong.

Данные хранятся в оперативной памяти и сбрасываются
при перезапуске приложения.

## Сборка

Необходимо установить JDK 25 и Maven.

Проверка версий:

```bash
java -version
mvn -version
```

Сборка проекта и запуск тестов:

```bash
mvn clean verify
```

Запуск приложения:

```bash
mvn spring-boot:run
```

Запуск собранного JAR:

```bash
java -jar target/repair-workshop-1.0.0.jar
```

Адрес приложения:

http://localhost:8080

## Жизненный цикл заявки

RECEIVED -> IN_PROGRESS -> READY -> ISSUED

Разрешены только последовательные переходы.

Для IN_PROGRESS необходимо указать существующего мастера.

Для READY необходимо указать непустое описание
результата ремонта.

Для ISSUED дополнительные данные не требуются.

Повторные, обратные переходы и пропуск статусов запрещены.

## Приоритеты и сроки ремонта

| Приоритет | Срок |
|---|---|
| NORMAL | 48 часов |
| URGENT | 8 часов |

По умолчанию используется NORMAL.

Время получения заявки определяется через Clock.

Срок ремонта рассчитывается при создании заявки
и сохраняется в поле deadline.

Заявка считается просроченной, если текущее время
строго больше deadline, а статус заявки —
RECEIVED или IN_PROGRESS.

## Демонстрационные данные

При запуске создаются два мастера:

| ID | Имя |
|---|---|
| 1 | Alex |
| 2 | Max |

И три заявки:

| ID | Устройство | Приоритет | Статус |
|---|---|---|---|
| 1 | Laptop | NORMAL | RECEIVED |
| 2 | Smartphone | URGENT | IN_PROGRESS |
| 3 | Tablet | NORMAL | READY |

## REST API

| Метод | URL | Назначение |
|---|---|---|
| POST | /tickets | Создание заявки |
| GET | /tickets/{id} | Получение заявки |
| GET | /tickets | Получение очереди |
| PATCH | /tickets/{id}/status | Изменение статуса |
| GET | /reports/workload | Отчёт о загрузке |
| POST | /reports/workload/export | Выгрузка CSV |

## Примеры запросов

Примеры приведены для Bash.

### Создание заявки

```bash
curl -i -X POST http://localhost:8080/tickets \
  -H "Content-Type: application/json" \
  -d '{
    "deviceName": "Computer",
    "issueDescription": "Does not start",
    "priority": "URGENT"
  }'
```

Ожидаемый результат: HTTP 201 Created
и заголовок Location.

При первом создании после запуска новая заявка
получит идентификатор 4.

### Получение заявки

```bash
curl -i http://localhost:8080/tickets/4
```

### Получение очереди

```bash
curl -i http://localhost:8080/tickets
```

### Фильтрация очереди

```bash
curl -i "http://localhost:8080/tickets?status=RECEIVED&priority=URGENT"
```

Фильтры можно использовать отдельно или одновременно.

Сортировка выполняется по следующим критериям:

1. URGENT перед NORMAL.
2. Время получения по возрастанию.
3. Идентификатор по возрастанию.

### Назначение мастера

```bash
curl -i -X PATCH http://localhost:8080/tickets/4/status \
  -H "Content-Type: application/json" \
  -d '{
    "status": "IN_PROGRESS",
    "technicianId": 1
  }'
```

### Завершение ремонта

```bash
curl -i -X PATCH http://localhost:8080/tickets/4/status \
  -H "Content-Type: application/json" \
  -d '{
    "status": "READY",
    "resolution": "Power supply replaced"
  }'
```

### Выдача устройства

```bash
curl -i -X PATCH http://localhost:8080/tickets/4/status \
  -H "Content-Type: application/json" \
  -d '{"status": "ISSUED"}'
```

### Запрещённый переход

Попытка выдать заявку со статусом RECEIVED:

```bash
curl -i -X PATCH http://localhost:8080/tickets/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "ISSUED"}'
```

Ожидаемый результат: HTTP 409 Conflict,
код INVALID_TRANSITION.

### Отчёт о загрузке

```bash
curl -i http://localhost:8080/reports/workload
```

Пример ответа сразу после запуска:

```json
{
  "byStatus": {
    "RECEIVED": 1,
    "IN_PROGRESS": 1,
    "READY": 1,
    "ISSUED": 0
  },
  "overdueCount": 0
}
```

## Обработка ошибок

Ошибки возвращаются в формате Problem Details.

| HTTP | Код |
|---|---|
| 400 | INVALID_REQUEST |
| 404 | TICKET_NOT_FOUND |
| 404 | TECHNICIAN_NOT_FOUND |
| 409 | INVALID_TRANSITION |
| 500 | REPORT_EXPORT_FAILED |

Порядок проверок при изменении статуса:

1. Корректность запроса.
2. Существование заявки.
3. Допустимость перехода.
4. Существование мастера, если требуется.

## Конфигурация

Основные настройки находятся в application.yml.

```yaml
repair:
  sla:
    normal: 48h
    urgent: 8h
  reports:
    directory: ./reports
```

Настройки SLA представлены типом Duration
и загружаются через @ConfigurationProperties.

Оба значения должны быть положительными.

URGENT должен быть строго меньше NORMAL.

### Изменение SLA без пересборки

```bash
java -jar target/repair-workshop-1.0.0.jar --repair.sla.urgent=4h
```

Новые срочные заявки получат срок 4 часа,
обычные — 48 часов.

Пример некорректной конфигурации:

```bash
java -jar target/repair-workshop-1.0.0.jar --repair.sla.urgent=50h
```

Приложение не должно запуститься.

## Дополнительный модуль: Files

Выгрузка отчёта:

```bash
curl -i -X POST http://localhost:8080/reports/workload/export
```

Файл сохраняется по пути:

reports/workload.csv

Формат файла:

- Кодировка UTF-8.
- Разделитель — запятая.
- Первая строка содержит заголовок.
- Далее перечисляются все статусы и число просрочек.

Пример:

```csv
metric,count
RECEIVED,1
IN_PROGRESS,1
READY,1
ISSUED,0
OVERDUE,0
```

Для публикации используется временный файл,
создаваемый в том же каталоге.

После успешной записи выполняется Files.move
с параметрами ATOMIC_MOVE и REPLACE_EXISTING.

Если атомарное перемещение не поддерживается,
обычное перемещение не выполняется.

При ошибке до публикации предыдущий отчёт
остаётся неизменным, а временный файл удаляется
при наличии соответствующих разрешений.

## Конкурентный доступ

Изменение заявки выполняется через
ConcurrentHashMap.compute().

Проверка текущего статуса и сохранение нового состояния
происходят внутри одной атомарной операции.

При одновременном назначении двух мастеров
только один запрос может завершиться успешно.

Второй получает INVALID_TRANSITION.

В заявке сохраняется идентификатор победившего мастера.

## Тестирование

Запуск всех тестов:

```bash
mvn clean verify
```

| Группа | Количество тестов |
|---|---:|
| Unit | 15 |
| Web | 12 |
| Integration | 3 |
| Configuration | 6 |
| Concurrency | 1 |
| CSV | 3 |
| Всего | 40 |

Unit-тесты выполняются без запуска Spring.

Для проверки времени используется Clock.fixed().

Web-тесты используют MockMvc.

Интеграционные тесты запускают Spring Boot
с HTTP-сервером на случайном порту.

Конкурентный тест использует CountDownLatch
для синхронизации потоков.

CSV-тесты проверяют успешную публикацию
и сохранение предыдущего отчёта при ошибке.

## CI

GitHub Actions автоматически выполняет сборку
и тестирование при push и pull request.

Используется JDK 25 и команда:

```bash
mvn -B clean verify
```
