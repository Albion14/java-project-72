# Анализатор страниц (Java)

[![hexlet-check](https://github.com/Albion14/java-project-72/actions/workflows/hexlet-check.yml/badge.svg)](https://github.com/Albion14/java-project-72/actions)

[![codecov](https://codecov.io/gh/Albion14/java-project-72/branch/main/graph/badge.svg)](https://codecov.io/gh/Albion14/java-project-72)

Учебный проект Хекслета: веб-приложение на Java, которое выполняет сетевые запросы и сохраняет данные в базу данных.

Учебный проект: https://ru.hexlet.io/programs/java
Как это должно работать: https://files.hexlet.app/a/f9wlja

## Стек

- Java 21 (OpenJDK)
- Gradle Wrapper 8.7
- Javalin 7.3.0

## Установка и запуск

Нужен JDK 21. Gradle отдельно устанавливать не требуется: проект использует Wrapper.

```bash
cd app
sh ./gradlew run
```

Сервер по умолчанию слушает порт `7070`. Чтобы задать порт через окружение:

```bash
PORT=8080 sh ./gradlew run
```

`PORT` должен быть целым числом от 1 до 65535. При отсутствующей переменной используется порт 7070; некорректное значение приводит к явной ошибке при запуске.

## Дистрибутив

Собрать и установить дистрибутив можно через Gradle:

```bash
cd app
sh ./gradlew installDist
```

Для сборки, используемой Dockerfile:

```bash
make -C app build
```

Для запуска установленного дистрибутива:

```bash
make -C app render-start
```

## Деплой

Render URL: будет добавлен после публикации приложения.

Проект подготовлен для Docker-деплоя на Render. Создайте Web Service из репозитория `Albion14/java-project-72`, выберите Docker environment и проверьте, что Render обнаружил корневой `Dockerfile`. После запуска проверьте логи сервиса и значение `PORT`, переданное платформой.

## Автоматические тесты Хекслета

Тесты Hexlet запускаются на каждый коммит. За них отвечает `.github/workflows/hexlet-check.yml`.

## О Хекслете

[Хекслет](https://ru.hexlet.io/) — школа программирования: авторские программы обучения с практикой, поддержкой наставников и реальными проектами, которые остаются в резюме. Этот репозиторий — один из таких проектов.
