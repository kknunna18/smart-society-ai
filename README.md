# Smart Society AI Assistant

Day 1 starter project: a single Spring Boot application with PostgreSQL, Spring Data JPA, and CRUD-style create/list
APIs for societies, apartments, and residents.

## Requirements

- JDK 21
- Gradle 8.x (or import the project into IntelliJ IDEA and use its Gradle integration)
- Docker Desktop, or a locally installed PostgreSQL instance

## 1. Start PostgreSQL

From the project root:

```bash
docker compose up -d
```

Development database settings:

- Database: `smart_society`
- Username: `society_user`
- Password: `society_dev_password`
- Port: `5432`

These credentials are for local development only. Do not use them in production.

## 2. Open in IntelliJ IDEA

1. Extract the ZIP.
2. In IntelliJ IDEA, choose **File → Open** and select the extracted `smart-society-ai` folder.
3. Import it as a Gradle project.
4. Set the Gradle JVM to JDK 21.
5. Allow Gradle to download dependencies.

If you have Gradle installed, you can also run:

```bash
gradle clean test
gradle bootRun
```

## 3. Run the application

The default application URL is `http://localhost:8080`.

Health check:

```text
GET http://localhost:8080/actuator/health
```

## 4. API examples

### Create a society

`POST /api/societies`

```json
{
  "code": "SOC001",
  "name": "Green Valley Residency",
  "address": "Hyderabad, Telangana"
}
```

### List societies

`GET /api/societies`

### Create an apartment

`POST /api/societies/1/apartments`

```json
{
  "apartmentNumber": "A101",
  "floorNumber": 1
}
```

### List apartments in a society

`GET /api/societies/1/apartments`

### Create a resident

`POST /api/apartments/1/residents`

```json
{
  "firstName": "Rahul",
  "lastName": "Sharma",
  "email": "rahul@example.com",
  "phone": "9876543210"
}
```

### List residents in an apartment

`GET /api/apartments/1/residents`

Create the society first, then an apartment using the returned society ID, then a resident using the returned apartment
ID.

## 5. Database configuration

The default configuration is in `src/main/resources/application.yml`.

You can override it with environment variables:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`

For example:

```bash
DB_URL=jdbc:postgresql://localhost:5432/smart_society
DB_USERNAME=society_user
DB_PASSWORD=society_dev_password
```

Hibernate schema generation is set to `update` for this learning project. For production, use Flyway migrations and set
`ddl-auto: validate`.

## Notes

- This is a learning starter, not a production-hardened application.
- API responses use DTOs rather than exposing JPA entities.
- The entity relationships are lazy on the many-to-one side.
- The project intentionally does not include Spring AI yet; AI integration comes in a later phase.
