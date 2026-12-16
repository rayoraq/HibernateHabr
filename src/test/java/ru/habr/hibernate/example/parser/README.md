# Модульные тесты парсера HabrPageParserTest и JsoupHabrParserTest

Уровень пирамиды: unit
Входные данные вынесены в приватные константы, общий хелпер `loadHtml()`, а также тестовые HTML-ресурсы (
`habr-sample.html` и сохраненные страницы `habr-all-1..3.html`).

## Тесты HTML-парсера `HabrPageParserTest`

| # | Метод                                                                       | Сценарий                                        | Ожидаемый результат                                                                               |
|---|-----------------------------------------------------------------------------|-------------------------------------------------|---------------------------------------------------------------------------------------------------|
| 1 | `givenSampleHtml_whenParse_thenExtractsAllFieldsOfFirstArticle`             | Парсинг синтетического файла с полной карточкой | Извлечены 3 статьи; у первой через `assertSoftly` проверены все поля                              |
| 2 | `givenCardWithoutOptionalFields_whenParse_thenSetsNullsWithoutErrors`       | Карточка без необязательных полей               | Поля `images` и `datetimePublished` равны `null`, список `hubs` пуст, исключения не выбрасываются |
| 3 | `givenSampleArticles_whenMappedToDto_thenDropsInvalidCardAndConvertsFields` | Маппинг распарсенных статей в Dto               | Невалидная карточка отброшена, склеен `previewText`, заполнены автор и хабы                       |
| 4 | `givenEmptyHtml_whenParse_thenReturnsEmptyList`                             | Передача пустого HTML-документа                 | Возвращается пустой список статей                                                                 |
| 5 | `givenRealSavedHabrPage_whenParseAndMap_thenProducesValidDtos`              | Параметризованный прогон по страницам Хабра     | Список DTO не пуст, никнейм автора не пустой, хотя бы у одной статьи есть хабы                    |

```bash
mvn test -Dtest=HabrPageParserTest
```

Результат:
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0

## Тесты оркестратора загрузки `JsoupHabrParserTest`

| # | Метод                                                                                  | Сценарий                                                                          | Ожидаемый результат                                                                              |
|---|----------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------|
| 1 | `givenOnePageFailsAndDuplicatesExist_whenParseArticles_thenSkipsFailedAndDeduplicates` | Загрузка 3 страниц с имитацией сбоя на 2-й странице и дубликатами между 1-й и 3-й | Ошибка на проблемной странице проигнорирована, дубликаты удалены, возвращены 2 уникальные статьи |
| 2 | `givenAllPagesFail_whenParseArticles_thenThrowsUncheckedIOException`                   | Имитация сбоя при загрузке всех запрошенных страниц                               | Выброшено исключение `UncheckedIOException`                                                      |

```bash
mvn test -Dtest=JsoupHabrParserTest
```

Результат:
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0

### Общий запуск тестов парсера

```bash
mvn test -Dtest=HabrPageParserTest,JsoupHabrParserTest
```

Результат:
Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
