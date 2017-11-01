# Just test aliases

default:
	echo "Invalid option ''. run 'make check'"

check:
	./gradlew test
	./gradlew connectedAndroidTest
