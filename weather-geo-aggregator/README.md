# Weather & Geo

Консольный агрегатор прогноза погоды и качества воздуха из Open-Meteo и данных о землетрясениях из USGS. Поддерживает разовый сбор и периодический параллельный опрос через пул потоков. Результаты приводятся к общей модели записи и сохраняются в JSON или CSV.

## Сборка и тестирование

Понадобятся JDK 24 и Maven. Выполните из этой папки.

```bash
mvn verify
```

Тесты проверяют обработку HTTP-ответов, работу агрегатора и экспорт. Отчёт JaCoCo создаётся в `target/site/jacoco/`.

## Запуск

```bash
mvn dependency:copy-dependencies -DincludeScope=runtime
java -cp 'target/classes:target/dependency/*' com.agregator.App
```

Пример разового сбора из всех источников в JSON.

```bash
java -cp 'target/classes:target/dependency/*' com.agregator.App --apis=all --format=json --file=output/weather-geo.json
```

Для периодического опроса добавьте `--periodic=true --n=3 --t=60`. Здесь `n` задаёт размер пула, а `t` — интервал в секундах. Работа с внешними API требует доступа к интернету. В PowerShell используйте `";"` как разделитель путей в classpath вместо `":"`.
