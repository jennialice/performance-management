# Performance Management

Trying out a few ideas from domain-driven design with Java 25 and Spring Boot.

## A couple of design choices

I kept the JPA annotations on the domain classes so I only have one set of models to maintain. The application services use repository interfaces to save and retrieve data. Spring Data JPA handles the database queries.

I use Keycloak for sign-in. KeycloakCurrentUser reads the signed-in user’s identity from their ID token.

[Editable draw.io file](./design/classes.drawio)

## Running it locally

Run `docker compose up -d` to start PostgreSQL and Keycloak. Once Keycloak is ready, run `mvn spring-boot:run` and open [localhost:8080](http://localhost:8080).

I use `mvn test` to run the tests with H2.
