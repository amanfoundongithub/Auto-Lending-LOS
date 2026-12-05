.PHONY: all build test clean format check-style init-dirs

all: build

# Generate directory scaffolding
init-dirs:
	mkdir -p libs/contracts/src/main/java/com/autolos/contracts/dto
	mkdir -p libs/contracts/src/main/java/com/autolos/contracts/events
	mkdir -p libs/contracts/src/main/java/com/autolos/contracts/enums
	mkdir -p libs/common-logging/src/main/java/com/autolos/logging
	mkdir -p libs/common-security/src/main/java/com/autolos/security
	mkdir -p libs/common-resilience/src/main/java/com/autolos/resilience
	mkdir -p apps/api-gateway/src/main/resources
	mkdir -p apps/iam-service/src/main/resources
	mkdir -p apps/customer-service/src/main/resources
	mkdir -p apps/application-service/src/main/resources
	mkdir -p web/dealer-portal web/underwriter-web web/admin-portal docker

# Build all backend Java microservices and libraries
build:
	./gradlew build -x test

# Run tests across all Java modules
test:
	./gradlew test

# Format code across backend and frontend
format:
	./gradlew spotlessApply
	pnpm run format

# Style check without modifications
check-style:
	./gradlew spotlessCheck

# Clean build artifacts
clean:
	./gradlew clean