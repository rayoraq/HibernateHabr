# Модульные тесты маппера PublicationMapperTest

Уровень пирамиды: unit
Входные данные вынесены в приватные константы и общий хелпер `sampleDto()`

| # | Метод                                                                              | Сценарий                                | Ожидаемый результат                                                                                           |
|---|------------------------------------------------------------------------------------|-----------------------------------------|---------------------------------------------------------------------------------------------------------------|
| 1 | `givenValidDto_whenToPublicationEntity_thenCopiesScalarFields`                     | DTO -> сущность                         | Через `assertThat` проверены `title`, `viewsCount`, `readingTime`                                             |
| 2 | `givenDtoWithFullTextUrl_whenToPublicationEntity_thenLinksInfoBidirectionally`     | DTO -> сущность, связь 1:1 с `Info`     | `publication.getInfo() != null`, `fullTextUrl == FULL_TEXT_URL`, обратная связь                               |
| 3 | `givenMappedAuthor_whenToPublicationEntity_thenLinksAuthorBidirectionally`         | DTO -> сущность, связь 1:N с `Author`   | Обратная связь, коллекция публикаций автора содержит `publication`                                            |
| 4 | `givenMappedCategories_whenToPublicationEntity_thenLinksCategoriesBidirectionally` | DTO -> сущность, связь M:N с `Category` | Имеет ожидаемы размер категории, каждая присвоенная категория содержит публикацию                             |
| 5 | `givenPublication_whenUpdatePublicationEntity_thenKeepsPrimaryKeys`                | Обновление существующей статьи          | `id` не изменились, скалярные поля обновились                                                                 |
| 6 | `givenPublication_whenUpdatePublicationEntity_synchronizesCategories`              | Обновление набора категорий статьи      | Итоговый `Set<Category>` равен переданному, у удаленной категории обратная связь пропала, у новой - появилась |
| 7 | `givenAuthor_whenUpdateAuthorEntity_keepsNickname`                                 | Обновление существующего автора         | `nickname` и `id` не меняются, остальные поля обновляются                                                     |

```bash
mvn test -Dtest=PublicationMapperTest
```

Результат:
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0

Покрытие класса PublicationMapperTest по JaCoCo: 95 % строк, 91 % веток