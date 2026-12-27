# Анализатор страниц (Java)

[![hexlet-check](https://github.com/Albion14/java-project-72/actions/workflows/hexlet-check.yml/badge.svg)](https://github.com/Albion14/java-project-72/actions)

[![CI](https://github.com/Albion14/java-project-72/actions/workflows/ci.yml/badge.svg)](https://github.com/Albion14/java-project-72/actions/workflows/ci.yml)

[![Coverage](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/DocLoki/java-project-72/main/.github/badges/jacoco.json)](https://github.com/DocLoki/java-project-72/actions/workflows/tests.yml)

Учебный проект Хекслета: веб-приложение на Java, которое выполняет сетевые запросы и сохраняет данные в базу данных.

Учебный проект: https://ru.hexlet.io/programs/java
Как это должно работать: https://files.hexlet.app/a/f9wlja

## Стек

- Java 21 (OpenJDK)
- Gradle Wrapper 8.7
- Javalin 7.3.0


## Установка и запуск

Нужен JDK 21. Gradle отдельно устанавливать не требуется: проект использует Wrapper.

### Клонируйте репозиторий:

```bash
git clone https://github.com/Albion14/java-project-72
cd java-project-72
```

### Запустите приложение
```bash
cd app
sh ./gradlew run
```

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

[Page Analyzer](https://java-project-72-1-wx0z.onrender.com/).


## Автоматические тесты Хекслета

Тесты Hexlet запускаются на каждый коммит. За них отвечает `.github/workflows/hexlet-check.yml`.

## О Хекслете

[Хекслет](https://ru.hexlet.io/) — школа программирования: авторские программы обучения с практикой, поддержкой наставников и реальными проектами, которые остаются в резюме. Этот репозиторий — один из таких проектов.
