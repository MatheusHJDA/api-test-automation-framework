# API Test Automation Framework

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://www.oracle.com/java/)
[![Groovy](https://img.shields.io/badge/Groovy-4.0-blue.svg)](https://groovy-lang.org/)
[![Spock](https://img.shields.io/badge/Spock-2.3-green.svg)](https://spockframework.org/)
[![Rest Assured](https://img.shields.io/badge/Rest%20Assured-5.3-red.svg)](https://rest-assured.io/)
[![Maven](https://img.shields.io/badge/Maven-3.8-C71A36.svg)](https://maven.apache.org/)

## 🎯 Overview

A comprehensive API test automation framework built with **Java**, **Groovy/Spock**, and **Rest Assured**. This framework demonstrates enterprise-level testing practices including API validation, database assertions, parameterized testing, and CI/CD integration.

## 🚀 Features

- ✅ **RESTful API Testing** - Complete CRUD operations validation
- ✅ **Groovy/Spock Framework** - BDD-style testing with data-driven tests
- ✅ **Rest Assured** - Powerful API testing library
- ✅ **JSON Schema Validation** - Automated response structure validation
- ✅ **Database Testing** - MySQL integration and data validation
- ✅ **Authentication Testing** - Token-based and session authentication
- ✅ **Error Handling** - Comprehensive negative testing scenarios
- ✅ **CI/CD Ready** - GitHub Actions integration
- ✅ **Detailed Reporting** - HTML and JSON test reports
- ✅ **Logging** - SLF4J with Logback for detailed test execution logs

## 🛠️ Tech Stack

| Technology | Purpose |
|------------|---------|
| Java 17 | Core programming language |
| Groovy 4.0 | Scripting for Spock tests |
| Spock Framework 2.3 | Testing framework with BDD support |
| Rest Assured 5.3 | REST API testing library |
| JUnit 5 | Test runner |
| MySQL | Database validation |
| Maven | Build and dependency management |
| GitHub Actions | CI/CD pipeline |
| Allure | Test reporting |

## 📋 Prerequisites

- Java JDK 17 or higher
- Maven 3.8+
- MySQL 8.0+ (optional, for database tests)
- Git

## 🔧 Installation

1. **Clone the repository**
```bash
git clone https://github.com/MatheusHJDA/api-test-automation-framework.git
cd api-test-automation-framework
```

2. **Install dependencies**
```bash
mvn clean install
```

3. **Configure environment (optional)**
```bash
cp src/test/resources/config.properties.example src/test/resources/config.properties
# Edit config.properties with your settings
```

## 🎮 Running Tests

### Run all tests
```bash
mvn test
```

### Run specific test class
```bash
mvn test -Dtest=UserAPITest
```

### Run tests by tag
```bash
mvn test -Dgroups="smoke"
```

### Run with specific profile
```bash
mvn test -P integration
```

## 📊 Test Coverage

The framework includes comprehensive test coverage for:

### API Testing
- **GET Requests** - Retrieve resources with various filters
- **POST Requests** - Create new resources with validation
- **PUT Requests** - Update existing resources
- **DELETE Requests** - Remove resources and verify deletion
- **PATCH Requests** - Partial updates

### Validation Types
- **Status Code Validation** - HTTP response codes (200, 201, 400, 404, 500)
- **Response Time** - Performance assertions
- **JSON Schema** - Structure validation
- **Response Body** - Content verification
- **Headers** - Header presence and values
- **Cookies** - Cookie management

### Advanced Testing
- **Parameterized Tests** - Data-driven testing with Spock `@Unroll`
- **Authentication** - Bearer token, Basic Auth, API keys
- **Error Scenarios** - Invalid requests, malformed data
- **Database Assertions** - Verify data persistence
- **Chained Requests** - Multi-step test scenarios

## 📁 Project Structure

```
api-test-automation-framework/
├── src/
│   ├── main/
│   │   └── java/
│   │       └── com/
│   │           └── qa/
│   │               ├── config/          # Configuration classes
│   │               ├── models/          # POJO models
│   │               ├── utils/           # Utility classes
│   │               └── helpers/         # Test helpers
│   └── test/
│       ├── groovy/
│       │   └── com/
│       │       └── qa/
│       │           └── specs/           # Spock test specifications
│       │               ├── UserAPISpec.groovy
│       │               ├── PostAPISpec.groovy
│       │               ├── AuthenticationSpec.groovy
│       │               └── DatabaseSpec.groovy
│       ├── java/
│       │   └── com/
│       │       └── qa/
│       │           └── tests/           # JUnit tests
│       └── resources/
│           ├── config.properties        # Test configuration
│           ├── test-data/              # Test data files
│           └── schemas/                # JSON schemas
├── .github/
│   └── workflows/
│       └── ci.yml                      # GitHub Actions CI/CD
├── pom.xml                             # Maven configuration
└── README.md
```

## 📝 Test Examples

### Example 1: Simple GET Request Test (Spock)
```groovy
def "should retrieve user by ID successfully"() {
    given: "a valid user ID"
    def userId = 1
    
    when: "I send a GET request to retrieve the user"
    def response = given()
        .baseUri(BASE_URL)
        .pathParam("id", userId)
    .when()
        .get("/users/{id}")
    
    then: "the response should be successful"
    response.statusCode() == 200
    response.jsonPath().getInt("id") == userId
    response.jsonPath().getString("name") != null
}
```

### Example 2: Parameterized Test (Spock)
```groovy
@Unroll
def "should validate user creation with different data: #scenario"() {
    expect:
    given()
        .contentType(ContentType.JSON)
        .body([name: name, email: email])
    .when()
        .post("/users")
    .then()
        .statusCode(expectedStatus)
    
    where:
    scenario          | name      | email              | expectedStatus
    "valid data"      | "John"    | "john@email.com"   | 201
    "missing email"   | "John"    | null               | 400
    "invalid email"   | "John"    | "invalid"          | 400
}
```

### Example 3: Database Validation
```groovy
def "should verify user exists in database after creation"() {
    given: "a new user payload"
    def newUser = [name: "Test User", email: "test@email.com"]
    
    when: "I create the user via API"
    def response = createUser(newUser)
    def userId = response.jsonPath().getInt("id")
    
    then: "the user should exist in the database"
    def dbUser = dbHelper.getUserById(userId)
    dbUser.name == newUser.name
    dbUser.email == newUser.email
}
```

## 🔍 Continuous Integration

The project uses **GitHub Actions** for CI/CD:

- ✅ Automated test execution on push/PR
- ✅ Multiple Java versions testing (11, 17)
- ✅ Test report generation
- ✅ Code coverage analysis
- ✅ Artifact storage

## 📈 Reporting

Test reports are generated in multiple formats:

- **Surefire Reports** - `target/surefire-reports/`
- **Allure Reports** - Run `mvn allure:serve`
- **Console Output** - Real-time test execution logs

## 🎯 Best Practices Implemented

1. **Page Object Model (POM)** - Organized test structure
2. **DRY Principle** - Reusable components and utilities
3. **Clear Assertions** - Readable and maintainable tests
4. **Separation of Concerns** - Test data, logic, and configuration separated
5. **Logging** - Detailed execution logs for debugging
6. **Error Handling** - Graceful failure management
7. **Configuration Management** - Environment-based configurations

## 🤝 Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

## 📄 License

This project is licensed under the MIT License.

## 👤 Author

**Matheus Mendes de Brito**
- LinkedIn: [linkedin.com/in/matheusmendesb01](https://www.linkedin.com/in/matheusmb01/)
- GitHub: [@MatheusHJDA](https://github.com/MatheusHJDA)
- Email: matheusmbrito701@gmail.com

## 🙏 Acknowledgments

- [JSONPlaceholder](https://jsonplaceholder.typicode.com/) - Free fake API for testing
- [Rest Assured](https://rest-assured.io/) - Java DSL for testing REST services
- [Spock Framework](https://spockframework.org/) - Testing and specification framework

---

**⭐ If you find this project useful, please consider giving it a star!**
