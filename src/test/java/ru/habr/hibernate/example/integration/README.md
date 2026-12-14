# Интеграционные тесты HabrSyncIntegrationTest

Уровень пирамиды: integration
Поднимается настоящая Hibernate `SessionFactory` на тестовой БД

| # | Метод                                                                         | Сценарий                                                        | Ожидаемый результат                                                                    |
|---|-------------------------------------------------------------------------------|-----------------------------------------------------------------|----------------------------------------------------------------------------------------|
| 1 | `givenTwoArticlesWithSharedAuthor_whenFirstSync_thenInsertsWithoutDuplicates` | Первая синхронизация двух статей одного автора с общей рубрикой | 2 `Publication`, 2 `Info`, 1 `Author`, 3 `Category`, 4 строки в связующей таблице      |
| 2 | `givenExistingArticle_whenRepeatedSync_thenUpdatesFieldsAndKeepsPrimaryKeys`  | Повторная синхронизация той же статьи с новыми параметрами      | Дубликатов нет, `id` публикации и `Info` сохранены                                     |
| 3 | `givenSameBatchTwice_whenSyncRepeatedly_thenDataIsIdempotent`                 | Один и тот же батч синхронизируется 3 раза                      | 1 `Publication`, 1 `Author`, 2 `Category`, 2 строки в связующей таблице дубликатов нет |
| 4 | `givenInvalidArticle_whenSync_thenRollsBackEverything`                        | `title = null` при `nullable=false`                             | Исключение не пробрасывается наружу; все откатилось до 0                               |
| 5 | `givenBrokenAndGoodArticles_whenSync_thenGoodOneIsSaved`                      | Батч из невалидной и валидной статей                            | Валидная статья сохранена, невалидная нет                                              |

Команда:

```bash
mvn test -Dtest=HabrSyncIntegrationTest
```

Результат:
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0

Покрытие класса HabrSyncService по JaCoCo: 100 % строк, 87 % веток
Покрытие класса PublicationMapper по JaCoCo: 98 % строк, 91 % веток
Покрытие классов репозиториев по JaCoCo: 58 % строк, 0 % веток (в тестах синхронизации вызываются только методы поиска
по ключу, а вспомогательные методы вроде findAllWithDetails() или методы удаления не задействованы)