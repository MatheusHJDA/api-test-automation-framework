# Contributing to API Test Automation Framework

Thank you for considering contributing to this project! This document outlines the process for contributing.

## Getting Started

1. **Fork the repository**
2. **Clone your fork**
   ```bash
   git clone https://github.com/YOUR_USERNAME/api-test-automation-framework.git
   ```
3. **Create a branch**
   ```bash
   git checkout -b feature/your-feature-name
   ```

## Development Setup

### Prerequisites
- Java JDK 17+
- Maven 3.8+
- Git
- IDE (IntelliJ IDEA, Eclipse, or VS Code)

### Installation
```bash
cd api-test-automation-framework
mvn clean install
```

### Running Tests
```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=UserAPISpec

# Run tests by tag
mvn test -Dgroups="smoke"
```

## Code Style Guidelines

### Java Code
- Follow standard Java naming conventions
- Use meaningful variable and method names
- Add JavaDoc comments for public methods and classes
- Keep methods focused and concise (Single Responsibility Principle)

### Groovy/Spock Tests
- Use descriptive test names following the pattern: `should [expected behavior] when [condition]`
- Use the `given-when-then` structure
- Leverage Spock's `@Unroll` for data-driven tests
- Keep test data close to the test that uses it

### Example Test Structure
```groovy
def "should retrieve user successfully when valid ID is provided"() {
    given: "a valid user ID"
    def userId = 1
    
    when: "I send a GET request"
    def response = get("/users/${userId}")
    
    then: "I should receive the user data"
    response.statusCode() == 200
    response.jsonPath().getInt("id") == userId
}
```

## Test Coverage

- Aim for high test coverage (>80%)
- Write tests for both happy paths and error scenarios
- Include edge cases and boundary conditions
- Add integration tests for critical workflows

## Pull Request Process

1. **Update Documentation**
   - Update README.md if you add new features
   - Add JavaDoc/comments for new code
   - Update CHANGELOG.md

2. **Write Tests**
   - All new features must include tests
   - Ensure existing tests still pass
   - Add integration tests if applicable

3. **Code Quality**
   - Follow existing code style
   - No compiler warnings
   - Clean up commented code
   - Remove debug statements

4. **Commit Messages**
   ```
   type(scope): brief description
   
   Detailed explanation of changes
   
   Fixes #issue_number
   ```
   
   Types: `feat`, `fix`, `docs`, `test`, `refactor`, `chore`

5. **Submit PR**
   - Provide clear description of changes
   - Link related issues
   - Ensure CI checks pass
   - Request review from maintainers

## Testing Checklist

Before submitting a PR, ensure:

- [ ] All tests pass locally (`mvn test`)
- [ ] Code follows project style guidelines
- [ ] New tests added for new functionality
- [ ] Documentation updated
- [ ] No console errors or warnings
- [ ] CI/CD pipeline passes

## Reporting Issues

### Bug Reports
Include:
- Clear title and description
- Steps to reproduce
- Expected vs actual behavior
- Environment details (Java version, OS, etc.)
- Stack trace if applicable

### Feature Requests
Include:
- Use case/motivation
- Proposed solution
- Alternative solutions considered
- Potential impact

## Code Review Process

1. Maintainers review PRs within 2-3 business days
2. Address review feedback
3. Maintain constructive dialogue
4. Once approved, PR will be merged

## Questions?

Feel free to:
- Open an issue for questions
- Reach out via email: matheusmbrito701@gmail.com
- Connect on [LinkedIn](https://linkedin.com/in/matheusmendesb01)

## License

By contributing, you agree that your contributions will be licensed under the MIT License.

---

Thank you for contributing! 🎉
