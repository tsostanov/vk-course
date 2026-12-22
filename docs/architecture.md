# Архитектура каталога

Каталог находится в модуле `:homework-04`. [MainActivity](../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/MainActivity.kt) устанавливает тему и запускает Compose-навигацию.

| Пакет | Ответственность | Примеры |
| --- | --- | --- |
| `presentation` | Экраны Compose, навигация и ViewModel. ViewModel формируют состояние для экранов и обрабатывают события. | [AppDetailsScreen](../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/presentation/AppDetailsScreen.kt), [AppDetailsViewModel][details-vm], [AppNavigation][nav] |
| `domain` | Модели, контракт репозитория и сценарии работы каталога. | [AppDetails](../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/domain/model/AppDetails.kt), [AppRepository](../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/domain/repository/AppRepository.kt), [GetCatalogAppsUseCase](../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/domain/usecase/GetCatalogAppsUseCase.kt) |
| `data` | Получение данных через Retrofit, хранение карточек и Wishlist в Room, преобразование DTO и записей базы в доменные модели. | [AppRepositoryImpl][repository], [CatalogApi][api], [AppDetailsDao][dao] |
| `di` | Конфигурация графа Hilt. Модули связывают интерфейсы с реализациями и создают сетевые и локальные зависимости. | [AppModule][app-module], [NetworkModule][network-module], [DatabaseModule][database-module] |

## Как карточка получает данные

1. При нажатии на приложение [AppNavigation][nav] открывает маршрут `app/{appId}`. `AppDetailsViewModel` берёт `appId` из `SavedStateHandle`.
2. При создании [AppDetailsViewModel][details-vm] подписывается на `appRepository.observeAppDetails(appId)` и вызывает `loadAppDetails()`. Последний запускает `appRepository.getAppDetails(appId)` для обновления карточки с сервера.
3. [AppRepositoryImpl][repository] запрашивает данные через [RemoteAppCatalogDataSource][remote]. Он обращается к [CatalogApi][api] и при HTTP 404 пробует маршрут `catalog/{id}`. [AppDetailsMapper][mapper] переносит `screenshotUrlList` из DTO в `AppDetails.screenshotUrls`. Репозиторий сохраняет карточку через `AppDetailsDao.saveRemoteDetails()`, сохраняя локальное значение Wishlist.
4. [AppDetailsDao][dao] возвращает `Flow` записи по `appId`. Репозиторий преобразует запись в `AppDetails`, а ViewModel публикует `AppDetailsState.Content` в своём `StateFlow`. Так экран получает закешированные и обновлённые данные, в том числе изменения Wishlist. Если сетевой запрос завершается ошибкой до появления контента, ViewModel показывает состояние `Error`.
5. [AppDetailsScreen][details-screen] читает `viewModel.state` через `collectAsStateWithLifecycle()`. При изменении состояния Compose повторно выполняет затронутые части экрана и отображает загрузку, ошибку или содержимое карточки. Экран передаёт `screenshotUrls` галерее, а индекс открытого снимка хранит в состоянии Compose. [ScreenshotViewer](../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/presentation/ScreenshotViewer.kt)

## Как Hilt создаёт ViewModel

[AppNavigation][nav] передаёт запись маршрута в `hiltViewModel(entry)`, поэтому экземпляр связан с карточкой и получает аргумент `appId` через `SavedStateHandle`. [AppDetailsViewModel][details-vm] объявляет зависимости в конструкторе `@Inject` и помечена `@HiltViewModel`.

[AppModule][app-module] связывает `AppRepository` с `AppRepositoryImpl`, а `AppCatalogDataSource` с `RemoteAppCatalogDataSource`. Hilt передаёт репозиторию этот источник и `AppDetailsDao` из [DatabaseModule][database-module]. [NetworkModule][network-module] создаёт `CatalogApi` для сетевого источника.

[details-vm]: ../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/presentation/AppDetailsViewModel.kt
[details-screen]: ../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/presentation/AppDetailsScreen.kt
[nav]: ../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/presentation/AppNavigation.kt
[repository]: ../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/data/repository/AppRepositoryImpl.kt
[api]: ../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/data/network/CatalogApi.kt
[dao]: ../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/data/local/AppDetailsDao.kt
[remote]: ../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/data/source/RemoteAppCatalogDataSource.kt
[mapper]: ../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/data/mapper/AppDetailsMapper.kt
[app-module]: ../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/di/AppModule.kt
[network-module]: ../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/di/NetworkModule.kt
[database-module]: ../assignments/04-compose-app-list/src/main/java/com/example/vkcourse/applist/di/DatabaseModule.kt
