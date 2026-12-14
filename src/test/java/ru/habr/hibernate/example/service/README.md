# Модульные тесты сервиса HabrSyncServiceTest

Уровень пирамиды: unit + interaction
БД, Hibernate и Spring не используются - все зависимости заменены моками Mockito, маппер - реальный экземпляр с
аннотацией `@Spy`.

| # | Метод                                                                        | Сценарий                              | Ожидаемый результат                                                                     |
|---|------------------------------------------------------------------------------|---------------------------------------|-----------------------------------------------------------------------------------------|
| 1 | `givenNewDto_whenSaveOrUpdateArticles_thenSavesEntitiesAndCommits`           | DTO -> новая статья                   | Автор, 2 категории и публикация сохранены                                               |
| 2 | `givenExistingArticle_whenSaveOrUpdateArticles_thenUpdatesWithoutDuplicates` | Существующая статья                   | Ни один `save()` не вызван, `viewsCount` обновлен до `UPDATED_VIEWS`, `commit()` вызван |
| 3 | `givenSaveFailure_whenSaveOrUpdateArticles_thenRollsBack`                    | Падение при сохранении публикации     | Исключение не пробрасывается наружу, `rollback()` вызван, а `commit()` - нет            |
| 4 | `givenInactiveTransaction_whenSaveOrUpdateArticles_thenDoesNotRollback`      | Транзакция уже неактивна              | Исключение не пробрасывается наружу, `rollback()` не вызван, `commit()` не вызван       |
| 5 | `givenFirstArticleFails_whenSaveOrUpdateArticles_thenSecondArticleSucceeds`  | Первая статья падает, вторая проходит | `getCurrentSession()` вызван 2 раза, `rollback()` - 1 раз, `commit()` - 1 раз           |
| 6 | `givenEmptyList_whenSaveOrUpdateArticles_thenDoesNothing`                    | Пустой список                         | `getCurrentSession()` и ни один репозиторий не вызывается                               |

## Ход проведения

Команда:

```bash
mvn test -Dtest=HabrSyncServiceTest
```

Результат:
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0

Покрытие класса HabrSyncService по JaCoCo: 100 % строк, 87 % веток