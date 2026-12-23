ifeq ($(OS),Windows_NT)
GRADLEW = gradlew.bat
else
GRADLEW = sh ./gradlew
endif

setup:
	$(GRADLEW) installDist

build: setup

render-start:
	./build/install/app/bin/app