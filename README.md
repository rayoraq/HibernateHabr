# HibernateHabr

Сбор статей habr.com в БД через Hibernate
Репозиторий: https://github.com/rayoraq/HibernateHabr |
CI: ![CI](https://github.com/rayoraq/HibernateHabr/actions/workflows/ci.yml/badge.svg)

## Стек

JDK 25, Maven, Hibernate 7.4.15, H2 2.5.252, Jsoup, Logback, JUnit 5, Mockito, JaCoCo

## Запуск

- Демо с заглушкой: `mvn compile exec:java` или Run `Main` (парсер mock, H2-консоль :8082, логи в `logs/`)
- Реальный парсер: `-Dparser=jsoup`
- Тесты и покрытие: `mvn clean verify` с `target/site/jacoco/index.html`

## Архитектура

Main -> Application -> SyncScheduler -> SyncJob -> HabrParser / HabrSyncService -> Synchronizers -> Repositories ->
Hibernate -> БД

## Структура проекта

## Тесты (пирамида)

| Уровень     | Пакет           | Что проверяет            | Подробности                                                  |
|-------------|-----------------|--------------------------|--------------------------------------------------------------|
| Unit        | mapper, service | маппер и сервис без БД   | [mapper](src/test/java/.../mapper/README.md), [service](...) |
| Integration | integration     | H2 + Hibernate           | [integration](...)                                           |
| Parser      | parser          | разбор сохранённых HTML  | [parser](...)                                                |
| Scheduler   | scheduler       | периодичность, живучесть | [scheduler](...)                                             |

## Покрытие (JaCoCo, дата прогона)

| Пакет     | Строки  | Ветки   |
|-----------|---------|---------|
| ...       | ..%     | ..%     |
| **Итого** | **..%** | **..%** |

## Логи

`logs/normal.log` (INFO), `logs/error.log` (WARN/ERROR); образцы в `docs/logs-sample/`.

## Известные ограничения

Рейтинг автора numeric(3,2); селекторы Habr могут устареть; расхождения методичек (ArticleMapper = PublicationMapper,
getCurrentSession вместо openSession).
