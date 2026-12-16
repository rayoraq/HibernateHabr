# HibernateHabr

Сбор статей habr.com в БД через Hibernate
Репозиторий: https://github.com/rayoraq/HibernateHabr |
CI: ![CI](https://github.com/rayoraq/HibernateHabr/actions/workflows/ci.yml/badge.svg)

## Стек

JDK 25, Maven, Hibernate 7.4.15, H2 2.5.252, Jsoup, Logback, JUnit 5, Mockito, JaCoCo

## Запуск

- Демо с заглушкой: `mvn compile exec:java` или Run `Main`
- Реальный парсер: `-Dparser=jsoup`
- Тесты и покрытие: `mvn clean verify` с `target/site/jacoco/index.html`

## Архитектура

Main -> Application -> SyncScheduler -> SyncJob -> HabrParser / HabrSyncService -> Synchronizers -> Repositories ->
Hibernate -> БД

## Структура проекта

## Тесты

| Уровень     | Пакет           | Что проверяет            | 
|-------------|-----------------|--------------------------|
| Unit        | mapper, service | маппер и сервис без БД   | 
| Integration | integration     | H2 + Hibernate           |
| Parser      | parser          | разбор сохранённых HTML  |                                                                                                                  |
| Scheduler   | scheduler       | периодичность, живучесть |                                                                                                                        |

## Покрытие

| Пакет     | Строки  | Ветки   |
|-----------|---------|---------|
| ...       | ..%     | ..%     | (лень писать)
| **Итого** | **88%** | **74%** |

## Логи

Записываются в `logs/normal.log`, `logs/error.log`
