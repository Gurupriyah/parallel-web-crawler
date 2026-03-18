# Maven Test Project

A simple Maven project demonstrating basic Java application structure and testing practices.

## Project Overview

This is a starter Maven project that provides a basic template for Java applications with:
- Maven build configuration
- Basic application structure
- Unit testing setup

## Project Structure

```
maven-test/
├── src/
│   ├── main/java/org/example/
│   │   └── App.java
│   └── test/java/org/example/
│       └── AppTest.java
├── pom.xml
└── README.md
```

## Building the Project

### Prerequisites
- Java 8 or higher
- Maven 3.6 or higher

### Build Command

```bash
mvn clean install
```

### Run Tests

```bash
mvn test
```

### Package JAR

```bash
mvn package
```

## Dependencies

- **JUnit** 4.13.2 - Unit testing framework

## Usage

This is a template project. You can modify the `App.java` class to add your own application logic and write corresponding tests in `AppTest.java`.

## License

This project is part of the Udacity Advanced Java Programming course.


