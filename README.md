# BFHL Qualifier 1 - Java (Minimal)

Spring Boot app that on startup:
- Calls `generateWebhook` to get a webhook URL + access token.
- Chooses final SQL based on reg no parity.
- Submits the SQL to the webhook with JWT in `Authorization` header.

## How to build
```
mvn -DskipTests package
```

## How to run
```
java -jar target/assignment-0.0.1-SNAPSHOT.jar
```

## Where to edit
- `src/main/java/com/example/assignment/HiringService.java`
  - `NAME`, `REG_NO`, `EMAIL`
  - Replace SQL in `chooseSqlByRegNo()` if needed

## Final JAR
The built JAR is copied to `dist/` for GitHub:
- `dist/assignment-0.0.1-SNAPSHOT.jar`
