ifeq ($(OS),Windows_NT)
GRADLEW = gradlew.bat
NPM = npm.cmd
DEV_START = set APP_ENV=development&& npx.cmd --no concurrently --kill-others "npm:watch:css" "gradlew.bat run"
else
GRADLEW = sh ./gradlew
NPM = npm
DEV_START = APP_ENV=development npx --no concurrently --kill-others "npm:watch:css" "sh ./gradlew run"
endif

build-css:
	$(NPM) ci
	$(NPM) run build:css

setup: build-css
	$(GRADLEW) installDist

build: setup

render-start:
	./build/install/app/bin/app

start:
	$(DEV_START)
