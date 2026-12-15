# Модульные тесты планировщика SyncSchedulerTest

Уровень пирамиды: unit + concurrency
БД, Hibernate и Spring не поднимаются. Зависимости - моки Mockito, ручной исполнитель для детерминированных проверок
расписания и реальный для проверок периодичности/живучести

| # | Метод                                                                         | Сценарий                                              | Ожидаемый результат                                                                                                |
|---|-------------------------------------------------------------------------------|-------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------|
| 1 | `givenConfiguredScheduler_whenStart_thenRegistersTaskWithFixedDelay`          | `start()` с мок-executor                              | `executor.scheduleWithFixedDelay` вызван с `initialDelay = INITIAL_DELAY`, `period = PERIOD`, `unit = PERIOD_UNIT` |
| 2 | `givenRealExecutor_whenStart_thenTaskRepeatsAfterInterval`                    | Реальный executor                                     | За 5 с задача выполнилась >= 3 раз, интервал между запусками >= 80 мс                                              |
| 3 | `givenFailingTask_whenWrapperRuns_thenExceptionIsSwallowed`                   | Задача бросает `IllegalStateException`                | Не пробрасывает исключение наружу                                                                                  |
| 4 | `givenParserFailsFirstCycle_whenSchedulerRuns_thenNextCyclesStillCallService` | Парсер падает на 1-м вызове, дальше возвращает статью | `saveOrUpdateArticles` вызван >= 2 раз, `parseArticles` вызван >= 3 раз                                            |
| 5 | `givenDatabaseFailsFirstCycle_whenSchedulerRuns_thenNextCyclesSucceed`        | БД падает на 1-м вызове, дальше работает              | `saveOrUpdateArticles` вызван >= 2 раз после сбоя, планировщик продолжил работу                                    |

## Ход проведения

Команда:

```bash
mvn test -Dtest=SyncSchedulerTest
```

Результат:
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
Покрытие класса SyncScheduler по JaCoCo: 84 % строк, 50 % веток
