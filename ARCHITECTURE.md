# CurrencyFlow

Проект использует Kotlin, Compose Material 3 и MVVM. Для сборки нужны JDK 17 или 21, SDK 35 и Gradle Wrapper 8.12. Минимальная версия Android — 8.0 (API 26).

## Границы слоёв

- В domain/model находятся Currency, Rates, Source, Outcome и CurrencyError. Currency хранит код ISO, русское название и положительную стоимость одной единицы в рублях в BigDecimal. Rates объединяет список с уникальными кодами, дату курса LocalDate и источник DEMO, CACHE или NETWORK.
- В domain/repository определён CurrencyRepository. Его rates и favorites — единственные источники состояния курсов и множества кодов избранного. null означает отсутствие снимка. refresh() и setFavorite(code, enabled) возвращают Outcome<Unit>. Success подтверждает действие, Failure передаёт тип ошибки. Отмена корутины распространяется вызывающему коду.
- В domain/converter интерфейс CurrencyConverter.convert(amount, from, to) возвращает Outcome<BigDecimal>. Отрицательная сумма и неположительные курсы недопустимы. Расчёт проходит через рубли. Округление для отображения выполняет UI.
- CurrencyRepositoryImpl загружает курсы через Retrofit и хранит курсы и избранное в Room. Конвертацию выполняет RateConverter. FakeCurrencyRepository и DemoConverter используются только в тестах.
- В di/AppContainer выбираются реализации обоих контрактов. Для Room передавайте applicationContext через контейнер приложения. Экран получает зависимости через фабрику ViewModel, события меняют UiState, Compose наблюдает StateFlow с учётом жизненного цикла.

## Подключение данных

В data/remote разместить Retrofit и DTO для https://www.cbr-xml-daily.ru/daily_json.js, в data/local — Room, в data/mapper — преобразования. Для каждого CharCode делить Value на Nominal, RUB добавить со стоимостью 1. Дату брать из Date ответа с сохранением календарного дня источника. Сначала публиковать кэш, затем обновлять его транзакцией. При ошибке сохранять последний снимок и избранное. Не выполнять ввод-вывод на главном потоке.
