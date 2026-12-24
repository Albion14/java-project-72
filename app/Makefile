.PHONY: setup build build-css start render-start lint test

ifeq ($(OS),Windows_NT)
GRADLEW = gradlew.bat
GRADLE_RUN = cmd /c gradlew.bat run
NPM = npm.cmd
NPM_RUN = npm.cmd run
CONCURRENTLY = npx.cmd concurrently
START_ENV = set APP_ENV=development&&
else
GRADLEW = sh ./gradlew
GRADLE_RUN = ./gradlew run
NPM = npm
NPM_RUN = npm run
CONCURRENTLY = npx concurrently
START_ENV = APP_ENV=development
endif

setup: build-css
	$(GRADLEW) installDist

build: setup

build-css:
	$(NPM) ci
	$(NPM) run build:css

start:
	$(START_ENV) $(CONCURRENTLY) --kill-others "$(NPM_RUN) watch:css" "$(GRADLE_RUN)"

render-start:
	./build/install/app/bin/app

lint:
	$(GRADLEW) checkstyleMain checkstyleTest

test:
	$(GRADLEW) test
