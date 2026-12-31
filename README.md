# Event Booking Microservices --- Complete Learning & Interview Notes

> A structured reference for the Event Service and Booking Service that
> were implemented and tested with guidance. The focus is on the
> architecture, responsibilities, important code patterns, annotations,
> REST communication, transactions, validation, exception handling, and
> interview explanations.

------------------------------------------------------------------------

## 1. Project Overview

### 1.1 What the application does

The application allows customers to book seats for events.

It contains two independent Spring Boot microservices:

1.  **Event Service** --- owns events, seat availability, and
    reservations.
2.  **Booking Service** --- owns customer bookings and booking
    cancellation.

The Booking Service communicates with the Event Service over HTTP using
`RestTemplate`.

### 1.2 High-level architecture

``` text
                 Client / Postman
                        |
             +----------+----------+
             |                     |
       Booking Service        Event Service
        Port: 8080              Port: 8081
             |                     |
       bookingdb                eventdb
       (H2 database)            (H2 database)
             |
             | HTTP REST call using RestTemplate
             +-------------------------> Event Service
```

Important architecture rules:

-   Each microservice owns its own database.
-   Booking Service does not directly access Event Service's database.
-   Booking Service does not create JPA relationships to Event Service
    entities.
-   Communication between services happens through REST APIs and DTOs.
-   Each service can be developed, run, and tested independently.
-   A local database transaction in one service cannot automatically
    include the other service's database.

### 1.3 Technology stack

-   Java 17
-   Spring Boot
-   Maven
-   Spring Web MVC
-   Spring Data JPA
-   H2 database
-   Jakarta Bean Validation
-   Lombok
-   `RestTemplate`
-   SLF4J logging
-   Springdoc OpenAPI / Swagger UI

Not part of this implementation:

-   WebFlux / WebClient
-   Kafka
-   Redis
-   API Gateway
-   Docker
-   Spring Security
-   Distributed tracing

------------------------------------------------------------------------

## 2. Service Responsibilities

### 2.1 Event Service --- port 8081

Event Service is the source of truth for event capacity and
reservations.

Responsibilities:

-   Create events.
-   Retrieve all events.
-   Retrieve one event.
-   Update event information and capacity.
-   Reserve seats.
-   Release a reservation.
-   Prevent overbooking.
-   Maintain reservation status.

Database: `eventdb`.

### 2.2 Booking Service --- port 8080

Booking Service is the source of truth for customer bookings.

Responsibilities:

-   Create customer bookings.
-   Retrieve all bookings.
-   Retrieve one booking.
-   Cancel a booking.
-   Store the reservation ID returned by Event Service.
-   Call Event Service when seats need to be reserved or released.

Database: `bookingdb`.

### 2.3 Why two databases?

The services own different business data.

-   Event Service owns `Event` and `Reservation`.
-   Booking Service owns `Booking`.

If Booking Service needs event details, it calls Event Service rather
than querying the Event Service database.

This is called **database per service**.

------------------------------------------------------------------------

## 3. API Reference

### 3.1 Event Service APIs

Base URL: `http://localhost:8081`

  --------------------------------------------------------------------------------------------
  Method                  Endpoint                                     Purpose
  ----------------------- -------------------------------------------- -----------------------
  POST                    `/api/events`                                Create an event

  GET                     `/api/events`                                Get all events

  GET                     `/api/events/{eventId}`                      Get one event

  PUT                     `/api/events/{eventId}`                      Update an event

  POST                    `/api/events/reservations`                   Reserve seats

  DELETE                  `/api/events/reservations/{reservationId}`   Release a reservation
  --------------------------------------------------------------------------------------------

### 3.2 Booking Service APIs

Base URL: `http://localhost:8080`

  Method   Endpoint                      Purpose
  -------- ----------------------------- ------------------
  POST     `/api/bookings`               Create a booking
  GET      `/api/bookings`               Get all bookings
  GET      `/api/bookings/{bookingId}`   Get one booking
  DELETE   `/api/bookings/{bookingId}`   Cancel a booking

The DELETE booking endpoint represents a business cancellation
operation. It does not physically delete the booking row; it changes its
status to `CANCELLED`.

------------------------------------------------------------------------

## 4. Package Structure and Layer Responsibilities

A typical structure used in each service:

``` text
src/main/java/com/example/<service>/
|
+-- controller/
|   +-- EventController.java / BookingController.java
|
+-- service/
|   +-- EventService.java / BookingService.java
|
+-- repository/
|   +-- EventRepository.java / ReservationRepository.java
|   +-- BookingRepository.java
|
+-- entity/
|   +-- Event.java
|   +-- Reservation.java
|   +-- Booking.java
|
+-- dto/
|   +-- request and response records
|   +-- ApiError.java
|
+-- enums/
|   +-- ReservationStatus.java
|   +-- BookingStatus.java
|   +-- EventReservationStatus.java (Booking Service's remote DTO status)
|
+-- exception/
|   +-- custom exception classes
|   +-- GlobalExceptionHandler.java
|
+-- config/
|   +-- RestTemplateConfig.java
|
+-- client/
    +-- EventServiceClient.java (Booking Service only)
```

### Responsibilities

  -----------------------------------------------------------------------
  Layer / component                   Responsibility
  ----------------------------------- -----------------------------------
  Entity                              Represents a database table and its
                                      persisted data

  Enum                                Restricts a value to a known set of
                                      constants

  DTO                                 Defines data entering or leaving an
                                      API

  Repository                          Performs database operations

  Service                             Contains business rules and
                                      coordinates operations

  Controller                          Exposes HTTP endpoints and
                                      delegates to services

  Config                              Defines and configures reusable
                                      application beans

  Client                              Encapsulates communication with
                                      another service

  Custom exception                    Represents a meaningful application
                                      error

  Global exception handler            Converts exceptions into consistent
                                      HTTP responses
  -----------------------------------------------------------------------

**Important:** Controllers should not contain the main business logic.
Repositories should not be called directly from controllers in this
architecture.

------------------------------------------------------------------------

## 5. Entities and Database Design

### 5.1 Event entity

Event Service's `Event` entity contains:

-   `id` --- internal generated database ID.
-   `eventId` --- business identifier, unique.
-   `eventName`
-   `venue`
-   `totalSeats`
-   `availableSeats`
-   `createdAt`

When an event is created, `availableSeats` is initialized to
`totalSeats`.

The internal database ID and business ID have different purposes:

-   `id` is used internally by JPA/database relationships.
-   `eventId` is the identifier exposed through the business API.

### 5.2 Reservation entity

Event Service's `Reservation` contains:

-   `id` --- generated database ID.
-   `reservationId` --- unique business identifier, generated with
    `RES` + UUID.
-   `event` --- `@ManyToOne` relationship to Event.
-   `seatCount`
-   `status`
-   `createdAt`

A reservation belongs to one event. An event can have multiple
reservations.

The JPA relationship is internal to Event Service. Booking Service does
not share this entity.

### 5.3 Booking entity

Booking Service's `Booking` contains:

-   `id` --- generated database ID.
-   `bookingId` --- unique business identifier, generated with `BKG` +
    UUID.
-   `customerId`
-   `eventId` --- remote business ID, stored as a normal string.
-   `seatCount`
-   `reservationId` --- the reservation identifier returned by Event
    Service.
-   `status`
-   `createdAt`

There is deliberately no `@ManyToOne Event` relationship in Booking
Service because Event belongs to a different service and database.

### 5.4 Enum values

Event Service:

``` java
public enum ReservationStatus {
    RESERVED,
    RELEASED
}
```

Booking Service:

``` java
public enum BookingStatus {
    CONFIRMED,
    CANCELLED
}
```

Booking Service also has an `EventReservationStatus` enum to deserialize
the remote Event Service reservation response.

Persist enums as strings:

``` java
@Enumerated(EnumType.STRING)
private BookingStatus status;
```

Why `EnumType.STRING`?

-   Stores readable values such as `CONFIRMED`.
-   Avoids ordinal-number problems if enum ordering changes.
-   Makes database values easier to inspect.

### 5.5 Entity annotations

  -------------------------------------------------------------------------------------------
  Annotation                                              Purpose
  ------------------------------------------------------- -----------------------------------
  `@Entity`                                               Marks a class as a JPA entity

  `@Table(name = "...")`                                  Specifies the database table name

  `@Id`                                                   Marks the primary key

  `@GeneratedValue(strategy = GenerationType.IDENTITY)`   Lets the database generate the
                                                          primary key

  `@Column`                                               Configures a column, such as
                                                          `nullable` or `unique`

  `@ManyToOne`                                            Defines many child records
                                                          referencing one parent

  `@JoinColumn(name = "...")`                             Configures the foreign-key column

  `@Enumerated(EnumType.STRING)`                          Persists an enum by its name

  `@NoArgsConstructor`                                    Generates a no-argument constructor
                                                          needed by JPA

  `@Getter` / `@Setter`                                   Lombok generates getters and
                                                          setters

  `@PrePersist`                                           Lifecycle callback executed before
                                                          initial persistence

  `@PreUpdate`                                            Lifecycle callback executed before
                                                          an entity update
  -------------------------------------------------------------------------------------------

For timestamps, the project used constructor initialization with
`LocalDateTime.now()`. Lifecycle callbacks such as `@PrePersist` and
`@PreUpdate` are alternatives when timestamp assignment should be
managed centrally by JPA lifecycle hooks.

------------------------------------------------------------------------

## 6. DTOs and Validation

DTOs keep the API contract separate from the database entity.

### 6.1 Why DTOs?

Avoid returning JPA entities directly from controllers because:

-   The database structure should not dictate the public API.
-   Entities may contain relationships that cause unwanted
    serialization.
-   Request fields and response fields are often different.
-   Validation rules for incoming requests belong on request DTOs.
-   API changes can be made without unnecessarily changing database
    entities.

### 6.2 Important request DTOs

Event Service:

-   `CreateEventRequest`
    -   `eventId`
    -   `eventName`
    -   `venue`
    -   `totalSeats`
-   `UpdateEventRequest`
    -   fields allowed to be updated, including capacity.
-   `ReservationRequest`
    -   `eventId`
    -   `seatCount`

Booking Service:

-   `CreateBookingRequest`
    -   `customerId`
    -   `eventId`
    -   `seatCount`

Example record pattern:

``` java
public record CreateBookingRequest(
        @NotBlank String customerId,
        @NotBlank String eventId,
        @NotNull @Positive Integer seatCount
) {}
```

### 6.3 Important validation annotations

  -----------------------------------------------------------------------
  Annotation                          Meaning
  ----------------------------------- -----------------------------------
  `@NotNull`                          Value must not be null

  `@NotBlank`                         String must not be null, empty, or
                                      whitespace-only

  `@NotEmpty`                         String/collection/array must not be
                                      empty; whitespace-only strings are
                                      allowed

  `@Positive`                         Numeric value must be greater than
                                      zero

  `@Min(n)`                           Numeric value must be at least `n`

  `@Max(n)`                           Numeric value must not exceed `n`

  `@Valid`                            Triggers validation of the request
                                      object's constraints

  `@Validated`                        Enables method-level validation in
                                      supported Spring contexts
  -----------------------------------------------------------------------

Typical controller usage:

``` java
public ResponseEntity<BookingResponse> createBooking(
        @Valid @RequestBody CreateBookingRequest request) {
    // delegate to service
}
```

`@Valid` triggers Bean Validation. If a constraint fails, Spring MVC
raises `MethodArgumentNotValidException`, which can be handled
centrally.

### 6.4 Response DTOs

Examples:

-   `EventResponse`
-   `ReservationResponse`
-   `BookingResponse`
-   `EventReservationResponse`

The Booking Service has its own `EventResponse` and reservation response
DTOs to deserialize Event Service's JSON response. These are API
contract representations, not shared JPA entities.

------------------------------------------------------------------------

## 7. Repository Layer

Repositories abstract database access.

Typical pattern:

``` java
public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByBookingId(String bookingId);

    boolean existsByBookingId(String bookingId);
}
```

### Important concepts

-   `JpaRepository<Entity, ID>` supplies common CRUD and
    pagination/sorting operations.
-   `Optional<T>` represents a value that may or may not exist.
-   Spring Data derives queries from method names.
-   `findByBookingId(...)` is a derived query.
-   `existsByBookingId(...)` checks whether a matching record exists.

Event Service also used repository methods such as:

-   `findByEventId(...)`
-   `existsByEventId(...)`
-   `findByEventIdWithLock(...)`
-   `findByReservationId(...)`
-   `findByReservationIdWithLock(...)`

### Pessimistic locking

The Event Service used pessimistic write locks for critical
reservation/release operations.

A repository query can use:

``` java
@Lock(LockModeType.PESSIMISTIC_WRITE)
```

This requests a database lock while the transaction works with the
selected row.

Why it matters:

Imagine an event has 5 seats left. Two requests arrive at nearly the
same time, each trying to reserve 4 seats.

Without appropriate concurrency control, both requests might read 5
available seats and both attempt to reserve 4. This can cause
overbooking.

With a pessimistic write lock, one transaction obtains the lock first.
The other waits. After the first transaction commits, the second reads
the updated availability and is rejected.

The lock must be used within an appropriate transaction. A lock
annotation by itself is not a complete concurrency solution.

------------------------------------------------------------------------

## 8. Service Layer and Business Logic

### 8.1 EventService responsibilities

The Event Service implemented:

1.  Create event.
2.  Get all events.
3.  Get event by business ID.
4.  Update event.
5.  Create reservation.
6.  Release reservation.

Important business rules:

-   Event IDs must be unique.
-   Seat count must be positive.
-   Available seats cannot become negative.
-   A reservation cannot exceed available seats.
-   Event capacity cannot be reduced below the number of seats already
    reserved.
-   A released reservation cannot be released again.
-   Reservation and event updates must be consistent within the Event
    Service transaction.

### 8.2 Reservation flow

1.  Receive `ReservationRequest`.
2.  Validate seat count.
3.  Find and lock the event row.
4.  Check that enough seats are available.
5.  Decrease `availableSeats`.
6.  Create a reservation with a generated `RES` + UUID identifier.
7.  Set status to `RESERVED`.
8.  Persist changes and return a reservation response.

### 8.3 Release reservation flow

1.  Receive reservation ID.
2.  Find and lock the reservation.
3.  Reject if it is already `RELEASED`.
4.  Lock the associated event.
5.  Add the reserved seats back to `availableSeats`.
6.  Change reservation status to `RELEASED`.
7.  Persist changes and return/complete the operation.

### 8.4 BookingService responsibilities

The Booking Service implemented:

-   Create booking.
-   Get all bookings.
-   Get booking by ID.
-   Cancel booking.
-   Map entities to response DTOs.
-   Coordinate Event Service reservation/release calls.

### 8.5 Booking creation flow

1.  Client calls `POST /api/bookings`.
2.  Booking Controller validates the request and calls Booking Service.
3.  Booking Service creates an `EventReservationRequest`.
4.  Booking Service calls Event Service to reserve seats.
5.  Event Service checks capacity and returns a reservation response.
6.  Booking Service creates a Booking with:
    -   generated `BKG` + UUID,
    -   customer ID,
    -   event ID,
    -   seat count,
    -   returned reservation ID,
    -   status `CONFIRMED`.
7.  Booking Service saves the booking.
8.  Booking Service maps the saved entity to `BookingResponse`.
9.  Controller returns HTTP 201 Created.

**Important ordering:** Seats are reserved in Event Service before the
local booking record is saved.

### 8.6 Cancellation flow

1.  Client calls `DELETE /api/bookings/{bookingId}`.
2.  Booking Service finds the booking.
3.  If already cancelled, it throws `BookingAlreadyCancelledException`.
4.  Otherwise, it calls Event Service to release the stored reservation
    ID.
5.  If release succeeds, Booking Service changes status to `CANCELLED`.
6.  Booking Service saves the updated booking.
7.  Controller returns HTTP 204 No Content.

The row is retained for history; cancellation is represented by a status
change.

------------------------------------------------------------------------

## 9. RestTemplate --- Inter-Service HTTP Communication

`RestTemplate` is a synchronous HTTP client provided by Spring.

In this project, Booking Service uses it to call Event Service.

### 9.1 RestTemplateConfig

File: `config/RestTemplateConfig.java`

``` java
@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
```

What this does:

-   `@Configuration` marks the class as a source of Spring bean
    definitions.
-   `@Bean` tells Spring to call this method and register its returned
    object in the application context.
-   `RestTemplate` becomes injectable into other Spring-managed classes.

Why create a bean?

Instead of creating a new `RestTemplate` wherever needed, we define it
once and inject it through dependency injection.

For a production application, configure connection/read timeouts and
consider an appropriate HTTP client implementation. The basic bean above
was sufficient for this learning project.

### 9.2 application.properties

Booking Service:

``` properties
spring.application.name=booking-service
server.port=8080

spring.datasource.url=jdbc:h2:mem:bookingdb
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=

spring.jpa.hibernate.ddl-auto=update
spring.h2.console.enabled=true

event.service.base.url=http://localhost:8081
```

Event Service runs on port 8081 and uses its own H2 database
(`eventdb`).

The property name must match the `@Value` placeholder exactly:

``` java
@Value("${event.service.base.url}")
```

### 9.3 EventServiceClient

File: `client/EventServiceClient.java`

The client class encapsulates all HTTP calls to Event Service.

Typical structure:

``` java
@Component
public class EventServiceClient {

    private final RestTemplate restTemplate;
    private final String eventBaseUrl;

    public EventServiceClient(
            RestTemplate restTemplate,
            @Value("${event.service.base.url}") String eventBaseUrl) {
        this.restTemplate = restTemplate;
        this.eventBaseUrl = eventBaseUrl;
    }
}
```

Why `@Component`?

It registers the client as a Spring bean so Booking Service can inject
it.

Why constructor injection?

-   Makes required dependencies explicit.
-   Supports immutable `final` fields.
-   Makes unit testing easier.
-   Avoids field injection.

### 9.4 POST using postForEntity

Pattern used for reserving seats:

``` java
ResponseEntity<EventReservationResponse> response =
        restTemplate.postForEntity(
                eventBaseUrl + "/api/events/reservations",
                request,
                EventReservationResponse.class
        );

EventReservationResponse body = response.getBody();
```

Meaning of arguments:

1.  URL --- target endpoint.
2.  Request object --- serialized by Spring's HTTP message converters,
    typically to JSON.
3.  Response class --- tells Spring what Java type to deserialize the
    JSON into.

`postForEntity()` returns a `ResponseEntity<T>`, allowing access to
status, headers, and body.

### 9.5 GET using getForEntity

Pattern used to retrieve an event:

``` java
ResponseEntity<EventResponse> response =
        restTemplate.getForEntity(
                eventBaseUrl + "/api/events/" + eventId,
                EventResponse.class
        );

EventResponse body = response.getBody();
```

### 9.6 DELETE using delete

Pattern used to release a reservation:

``` java
restTemplate.delete(
        eventBaseUrl + "/api/events/reservations/" + reservationId
);
```

`delete()` performs the HTTP DELETE operation. It does not return a
response body.

### 9.7 Important RestTemplate behaviour

If Event Service returns a 4xx or 5xx response, the default
`RestTemplate` error handler generally throws an exception, such as:

-   `HttpClientErrorException` for 4xx.
-   `HttpServerErrorException` for 5xx.
-   Other `RestClientException` subclasses for client/communication
    failures.

This is important: a 409 response from Event Service does not normally
arrive as a successful response body from `postForEntity()`. The call
throws.

In our learning implementation, `EventServiceClient` caught exceptions
and wrapped them in a generic
`RuntimeException("Something went wrong", e)`.

**Observed consequence:** When Event Service returned 409 for
insufficient seats, the Booking Service's generic exception handler
returned 500 because the original downstream HTTP status was hidden by
the wrapper.

This behaviour was understood and intentionally left as-is for the
project wrap-up. A production improvement would preserve/translate
downstream status codes instead of flattening every failure into a
generic runtime exception.

### 9.8 RestTemplate versus WebClient

  -----------------------------------------------------------------------
  RestTemplate                        WebClient
  ----------------------------------- -----------------------------------
  Synchronous, blocking               Supports non-blocking reactive I/O

  Straightforward imperative          Reactive programming model
  programming                         

  Used in this project                Not used in this project

  Still encountered in existing       Common choice for new
  Spring applications                 reactive/non-blocking clients
  -----------------------------------------------------------------------

Do not claim this project used WebClient; it used RestTemplate.

------------------------------------------------------------------------

## 10. Transactions and Distributed-System Limitation

### 10.1 What `@Transactional` does

`@Transactional` marks a method/class for Spring transaction management.

Within one service and one transaction-managed database:

-   Changes can commit together.
-   If an applicable unchecked exception escapes the transactional
    method, Spring rolls back by default.
-   The database transaction protects consistency for that service's
    database operations.

Event Service used transactions for reservation/release operations so
that seat availability and reservation records are updated together.

### 10.2 Why one `@Transactional` cannot cover both services

Booking Service and Event Service have separate databases and separate
application processes.

A transaction in Booking Service cannot automatically roll back a
committed transaction in Event Service.

Example:

1.  Event Service successfully reserves 5 seats and commits.
2.  Booking Service fails while saving its booking.
3.  Booking Service's local transaction cannot undo Event Service's
    already committed transaction.

This is a distributed transaction problem.

### 10.3 Compensation implemented in Booking Service

The project attempted a compensating action:

1.  Reserve seats in Event Service.
2.  Try to save the local booking.
3.  If local persistence fails with `DataAccessException`, log the
    failure.
4.  Attempt to call Event Service to release the reservation.
5.  Log a compensation failure if release also fails.
6.  Rethrow the original local persistence exception.

Illustrative pattern:

``` java
EventReservationResponse reservation =
        eventServiceClient.reserveSeats(reservationRequest);

try {
    // Construct and save the local Booking.
} catch (DataAccessException ex) {
    log.error(
        "Failed to save booking. Attempting to release reservation: {}",
        reservation.reservationId(),
        ex
    );

    try {
        eventServiceClient.releaseReservation(reservation.reservationId());
    } catch (RuntimeException compensationException) {
        log.error(
            "Failed to release reservation: {}",
            reservation.reservationId(),
            compensationException
        );
    }

    throw ex;
}
```

This is **best-effort compensation**, not a fully reliable distributed
transaction.

Production systems may use durable retry mechanisms, an outbox pattern,
idempotent operations, or a Saga orchestration/choreography design.

------------------------------------------------------------------------

## 11. Entity-to-DTO Mapping

The service maps entities to response DTOs rather than returning
entities directly.

Example pattern:

``` java
private BookingResponse mapToBookingResponse(Booking booking) {
    return new BookingResponse(
            booking.getBookingId(),
            booking.getCustomerId(),
            booking.getEventId(),
            booking.getSeatCount(),
            booking.getReservationId(),
            booking.getStatus(),
            booking.getCreatedAt()
    );
}
```

Why have this method?

-   Keeps mapping logic in one place.
-   Prevents duplicate mapping code in multiple service methods.
-   Keeps controller responses consistent.
-   Separates persistence model from API model.

Used by:

-   Get booking by ID.
-   Get all bookings.
-   Create booking response.

For lists:

``` java
return bookingRepository.findAll()
        .stream()
        .map(this::mapToBookingResponse)
        .toList();
```

`this::mapToBookingResponse` is a method reference. It applies the
mapping method to each Booking in the stream.

------------------------------------------------------------------------

## 12. Custom Exceptions

Custom exceptions make application errors meaningful and allow different
HTTP responses for different failure cases.

### 12.1 Basic custom exception

``` java
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
```

Other project exceptions followed the same pattern:

``` java
public class InsufficientSeatsException extends RuntimeException {
    public InsufficientSeatsException(String message) {
        super(message);
    }
}
```

``` java
public class ResourceAlreadyExistsException extends RuntimeException {
    public ResourceAlreadyExistsException(String message) {
        super(message);
    }
}
```

Booking Service also used:

``` java
public class BookingAlreadyCancelledException extends RuntimeException {
    public BookingAlreadyCancelledException(String message) {
        super(message);
    }
}
```

### 12.2 Why extend RuntimeException?

`RuntimeException` is an unchecked exception.

-   Java does not force callers to catch it.
-   Java does not force the method to declare it with `throws`.
-   It can propagate up the call stack until a handler catches it.
-   Spring's default transaction rules roll back on unchecked exceptions
    that escape the transactional method.

### 12.3 What does `super(message)` mean?

`super(message)` calls the parent class constructor --- in this case,
`RuntimeException(String message)`.

The parent exception stores the message.

Later:

``` java
ex.getMessage()
```

returns the message passed to `super(message)`.

Example:

``` java
throw new ResourceNotFoundException(
        "Booking doesn't exist: " + bookingId
);
```

The exception carries the message `Booking doesn't exist: BKG...`.

### 12.4 Throwing an exception

``` java
Booking booking = bookingRepository.findByBookingId(bookingId)
        .orElseThrow(() ->
                new ResourceNotFoundException(
                        "Booking doesn't exist: " + bookingId
                ));
```

Execution:

1.  Repository returns an `Optional`.
2.  If it contains a booking, execution continues.
3.  If empty, `orElseThrow()` creates the custom exception.
4.  The exception propagates out of the service method.
5.  The global handler processes it.

------------------------------------------------------------------------

## 13. ApiError DTO

The project used a consistent error response DTO:

``` java
public record ApiError(
        LocalDateTime timeStamp,
        int statusCode,
        String error,
        String message,
        String path,
        Map<String, String> details
) {}
```

### Field purposes

  Field          Purpose
  -------------- ------------------------------------------------------
  `timeStamp`    When the error response was created
  `statusCode`   Numeric HTTP status, e.g. 404
  `error`        HTTP reason phrase, e.g. `Not Found`
  `message`      Human-readable application error
  `path`         Request URI that produced the error
  `details`      Optional field-level or additional error information

Why a DTO?

The Java exception is an internal application object. `ApiError` is the
structured representation sent to the API consumer.

Example JSON:

``` json
{
  "timeStamp": "2026-12-27T10:30:00",
  "statusCode": 404,
  "error": "Not Found",
  "message": "Booking doesn't exist: BKG101",
  "path": "/api/bookings/BKG101",
  "details": {}
}
```

------------------------------------------------------------------------

## 14. GlobalExceptionHandler

### 14.1 Why centralized exception handling?

Without centralized handling, each controller might need repetitive
try/catch blocks.

`@RestControllerAdvice` provides a central place to handle exceptions
thrown during controller request processing.

``` java
@RestControllerAdvice
public class GlobalExceptionHandler {
    // exception-handler methods
}
```

### 14.2 Important annotations

  ------------------------------------------------------------------------------
  Annotation                                 Purpose
  ------------------------------------------ -----------------------------------
  `@RestControllerAdvice`                    Centralized controller advice;
                                             combines controller advice with
                                             response-body behaviour

  `@ExceptionHandler(SomeException.class)`   Maps a matching exception type to a
                                             handler method

  `@ResponseBody`                            Sends the return value as the
                                             response body; already part of
                                             `@RestControllerAdvice` behaviour
  ------------------------------------------------------------------------------

### 14.3 Specific handler example

``` java
@ExceptionHandler(ResourceNotFoundException.class)
public ResponseEntity<ApiError> handleNotFound(
        ResourceNotFoundException ex,
        HttpServletRequest request) {

    return buildResponse(
            HttpStatus.NOT_FOUND,
            ex.getMessage(),
            request.getRequestURI(),
            Map.of()
    );
}
```

Explanation:

-   `ex` is the thrown exception object.
-   `ex.getMessage()` retrieves the message stored by `super(message)`.
-   `request.getRequestURI()` obtains the request path.
-   `HttpStatus.NOT_FOUND` selects HTTP 404.
-   `Map.of()` supplies an empty immutable map because there are no
    extra details.

### 14.4 Reusable buildResponse helper

``` java
private ResponseEntity<ApiError> buildResponse(
        HttpStatus status,
        String message,
        String path,
        Map<String, String> details) {

    ApiError error = new ApiError(
            LocalDateTime.now(),
            status.value(),
            status.getReasonPhrase(),
            message,
            path,
            details
    );

    return ResponseEntity.status(status).body(error);
}
```

What happens?

1.  `status.value()` returns the numeric status code, e.g. 404.
2.  `status.getReasonPhrase()` returns the reason phrase,
    e.g. `Not Found`.
3.  A new `ApiError` object is created.
4.  `ResponseEntity.status(status)` selects the HTTP status.
5.  `.body(error)` sets the response body.
6.  Spring serializes the DTO into JSON and sends it to the client.

Equivalent construction:

``` java
return new ResponseEntity<>(error, status);
```

### 14.5 Why `ResponseEntity`?

`ResponseEntity<T>` represents an HTTP response, including status,
headers, and body.

-   `.status(status)` sets the HTTP status.
-   `.body(error)` sets the response data.

Returning only an ordinary DTO does not provide the same explicit
control over the HTTP status.

### 14.6 What is `Map.of()`?

`Map.of()` is a Java 9+ factory method that creates an immutable map.

``` java
Map.of()
```

Creates an empty map.

``` java
Map.of("seatCount", "must be greater than 0")
```

Creates a map with one key-value pair.

Properties:

-   Immutable --- cannot add/remove entries.
-   Does not allow null keys or values.
-   Duplicate keys cause `IllegalArgumentException`.
-   Overloads support up to 10 key-value pairs.

Why pass it to `buildResponse()`?

The helper accepts `Map<String, String> details`. `Map.of()` supplies an
empty map when no extra details exist. For validation errors, a
populated map can be passed.

`Map.of()` itself is not mandatory. The `details` parameter is part of
the chosen reusable response design. `null` is another possibility, but
it results in a different JSON representation (`null` rather than `{}`).

### 14.7 Validation exception handler

Booking Service handled Spring's actual:

``` java
org.springframework.web.bind.MethodArgumentNotValidException
```

Do not create a custom class with the same name. Import Spring's
exception.

The handler extracts field-level validation messages from the binding
result. The essential mapping pattern was:

``` java
Map<String, String> details =
        ex.getBindingResult()
          .getFieldErrors()
          .stream()
          .collect(Collectors.toMap(
                  FieldError::getField,
                  error -> error.getDefaultMessage() != null
                          ? error.getDefaultMessage()
                          : "Invalid value",
                  (existing, replacement) -> existing
          ));
```

Explanation:

-   `getFieldErrors()` obtains errors for individual fields.
-   `FieldError::getField` supplies the map key.
-   `getDefaultMessage()` supplies the validation message.
-   The merge function keeps the existing message if duplicate field
    errors occur.

For `seatCount = 0`, the details map can contain:

``` json
{
  "seatCount": "must be greater than 0"
}
```

### 14.8 Exception-to-status mapping

The project used these mappings:

  ---------------------------------------------------------------------------------------
  Exception                                             HTTP status Meaning
  ------------------------------------ ---------------------------- ---------------------
  `ResourceNotFoundException`                                   404 Requested resource
                                                                    not found

  `InsufficientSeatsException`                                  409 Seat availability
                                                                    conflict

  `ResourceAlreadyExistsException`                              409 Duplicate resource

  `BookingAlreadyCancelledException`                            409 Invalid repeated
                                                                    cancellation

  `IllegalArgumentException`                                    400 Invalid business
                                                                    argument

  `MethodArgumentNotValidException`                             400 Request DTO
                                                                    validation failed

  Generic `Exception`                                           500 Unexpected server
                                                                    error
  ---------------------------------------------------------------------------------------

A generic fallback handler logs the unexpected exception and returns a
generic error message. Avoid exposing stack traces or internal
implementation details to clients.

### 14.9 Complete execution flow

For `GET /api/bookings/BKG101` when the booking does not exist:

``` text
Client
  |
  | GET /api/bookings/BKG101
  v
BookingController
  |
  | calls BookingService
  v
BookingService
  |
  | repository lookup returns Optional.empty()
  v
ResourceNotFoundException is created
  |
  | constructor calls super(message)
  v
Exception propagates up the call stack
  |
  v
GlobalExceptionHandler
  |
  | @ExceptionHandler(ResourceNotFoundException.class)
  v
buildResponse(...)
  |
  | creates ApiError
  | wraps it in ResponseEntity with 404
  v
Client receives HTTP 404 + JSON error body
```

Memory hook:

-   Custom exception --- identifies the error.
-   `super(message)` --- stores its message in the parent exception.
-   Global handler --- catches and translates it.
-   ApiError --- structures the error data.
-   ResponseEntity --- sends the HTTP response.

------------------------------------------------------------------------

## 15. Logging and Kibana

The project used SLF4J logging.

Example:

``` java
private static final Logger log =
        LoggerFactory.getLogger(BookingService.class);
```

Logging example:

``` java
log.error(
        "Failed to save booking. Attempting to release reservation: {}",
        reservationId,
        ex
);
```

Important points:

-   `{}` is the SLF4J parameter placeholder.
-   The reservation ID fills the placeholder.
-   Passing the exception as the final argument logs its stack trace.
-   `log.error()` does not automatically send logs to Kibana.

Typical ELK-style pipeline:

``` text
Spring Boot application
        |
        v
SLF4J API
        |
        v
Logging implementation (e.g. Logback)
        |
        v
Log collector (Filebeat / Fluent Bit / Logstash)
        |
        v
Elasticsearch
        |
        v
Kibana
```

Kibana is used to search, filter, and visualize logs indexed in
Elasticsearch. It is not called directly by `log.error()`.

------------------------------------------------------------------------

## 16. Configuration and Useful Annotations --- Consolidated Reference

  -----------------------------------------------------------------------
  Annotation                          Used for
  ----------------------------------- -----------------------------------
  `@SpringBootApplication`            Main application entry point;
                                      enables auto-configuration and
                                      component scanning

  `@RestController`                   Controller whose return values are
                                      written to the response body

  `@RequestMapping`                   Base or method-level request
                                      mapping

  `@GetMapping`                       Maps HTTP GET

  `@PostMapping`                      Maps HTTP POST

  `@PutMapping`                       Maps HTTP PUT

  `@DeleteMapping`                    Maps HTTP DELETE

  `@PathVariable`                     Reads a value from the URL path

  `@RequestParam`                     Reads a query parameter

  `@RequestBody`                      Deserializes the request body,
                                      usually JSON, into a Java object

  `@Valid`                            Triggers validation on a request
                                      object

  `@Service`                          Marks a service-layer Spring bean

  `@Repository`                       Marks a persistence component; also
                                      participates in persistence
                                      exception translation

  `@Component`                        Generic Spring-managed component

  `@Configuration`                    Declares a configuration class

  `@Bean`                             Registers the returned object as a
                                      Spring bean

  `@Value`                            Injects a property value

  `@Transactional`                    Defines transaction boundaries

  `@Lock`                             Configures a JPA lock mode for a
                                      repository query

  `@Query`                            Declares a custom repository query

  `@ExceptionHandler`                 Handles selected exception types

  `@RestControllerAdvice`             Centralized REST controller
                                      exception handling

  `@Entity`                           Marks a JPA entity

  `@Table`                            Configures the database table

  `@Id`                               Marks the primary key

  `@GeneratedValue`                   Configures generated primary keys

  `@Column`                           Configures a database column

  `@ManyToOne`                        Many-to-one JPA relationship

  `@JoinColumn`                       Configures the relationship's
                                      foreign-key column

  `@Enumerated`                       Configures enum persistence

  `@NoArgsConstructor`                Lombok-generated no-argument
                                      constructor

  `@Getter` / `@Setter`               Lombok-generated accessors

  `@RequiredArgsConstructor`          Lombok constructor for required
                                      fields, typically `final` fields

  `@NotBlank`                         Rejects null, empty, or
                                      whitespace-only strings

  `@NotNull`                          Rejects null

  `@Positive`                         Requires a positive number
  -----------------------------------------------------------------------

### Common URL distinction

# `@PathVariable` vs `@RequestParam` — Key Notes

## 1. Main difference

- **`@PathVariable`**: identifies which specific resource you want.
- **`@RequestParam`**: provides additional criteria, usually to filter or refine a request.

**Memory trick:**
- Path variable → Which resource?
- Request parameter → What condition or filter?

## 2. `@PathVariable`

Use it when the value is part of the resource's URL path and identifies that resource.

### Endpoint

```http
GET /api/bookings/BKG101
```

### Controller

```java
@GetMapping("/{bookingId}")
public ResponseEntity<BookingResponse> getBooking(
        @PathVariable String bookingId) {
    return ResponseEntity.ok(bookingService.getBookingById(bookingId));
}
```

Here, `BKG101` identifies the booking to retrieve.

### Variations

**Explicitly specify the path variable name:**

```java
@GetMapping("/{bookingId}")
public ResponseEntity<BookingResponse> getBooking(
        @PathVariable("bookingId") String id) {
    // ...
}
```

Use this when the Java parameter name differs from the URL placeholder, or when you want to make the mapping explicit.

**Multiple path variables:**

```http
GET /api/events/EVT101/bookings/BKG101
```

```java
@GetMapping("/{eventId}/bookings/{bookingId}")
public ResponseEntity<?> getBooking(
        @PathVariable String eventId,
        @PathVariable String bookingId) {
    // ...
}
```

Use this when the URL represents a resource within another resource's context. Only model a nested URL when that relationship is meaningful to your API.

## 3. `@RequestParam`

Use it when the value is an additional query criterion, commonly for filtering, searching, pagination or sorting.

### Endpoint

```http
GET /api/bookings?status=CONFIRMED
```

### Controller

```java
@GetMapping
public ResponseEntity<List<BookingResponse>> getBookings(
        @RequestParam BookingStatus status) {
    // ...
}
```

Here, `status` filters the booking collection.

### Variations

**Optional parameter:**

```java
@RequestParam(required = false) BookingStatus status
```

Use when the client may send the parameter or omit it.

**Default value:**

```java
@RequestParam(defaultValue = "CONFIRMED") BookingStatus status
```

Use when a sensible default should apply if the client omits the parameter. `defaultValue` also makes the parameter non-required.

**Explicit query parameter name:**

```java
@RequestParam("status") BookingStatus bookingStatus
```

Use when the query parameter name differs from the Java variable name, or to make the mapping explicit.

**Multiple query parameters:**

```http
GET /api/bookings?status=CONFIRMED&customerId=CUST101
```

```java
@GetMapping
public ResponseEntity<?> getBookings(
        @RequestParam(required = false) BookingStatus status,
        @RequestParam(required = false) String customerId) {
    // ...
}
```

Use when the collection needs more than one optional filter.

## 4. Using both together

```http
GET /api/products/101/reviews?rating=5
```

```java
@GetMapping("/{productId}/reviews")
public ResponseEntity<?> getReviews(
        @PathVariable Long productId,
        @RequestParam(required = false) Integer rating) {
    // ...
}
```

- `productId` identifies the product.
- `rating` filters the reviews belonging to that product.

This is a common and useful REST API pattern.

## 5. Choosing the right endpoint

| Endpoint | Meaning | Preferred annotation |
|---|---|---|
| `GET /api/products/101` | Retrieve one product | `@PathVariable` |
| `GET /api/products?id=101` | Filter the product collection by ID | `@RequestParam` |
| `GET /api/products/101/reviews?rating=5` | Reviews for product 101, filtered by rating | Both |

Both of the first two endpoint styles are technically valid. However, when retrieving one known resource by its identifier, `/api/products/101` is generally clearer and more RESTful. Query parameters are more suitable for filtering a collection.

## 6. Important points to remember

- `@PathVariable` is normally required because it is part of the matched URL path.
- `@RequestParam` is required by default. Use `required = false` when it is optional.
- Use `defaultValue` when an omitted query parameter should receive a fallback value.
- Query parameters are commonly used for filters, search, pagination and sorting.
- A missing required query parameter or an invalid value (for example, text where an integer is expected) normally results in HTTP `400 Bad Request`.
- Do not put every value in the path. Choose based on whether it identifies the resource or refines the request.

## Quick interview answer

`@PathVariable` extracts a value from the URI path and is generally used to identify a specific resource, such as `/api/bookings/BKG101`. `@RequestParam` extracts a query-string value and is generally used for optional filters or criteria, such as `/api/bookings?status=CONFIRMED`. They can be combined when a request identifies a resource and also needs filtering, such as `/api/products/101/reviews?rating=5`.


------------------------------------------------------------------------

## 17. Testing and Results

### 17.1 Successful end-to-end scenario

The services were run independently:

-   Event Service: port 8081.
-   Booking Service: port 8080.

Test scenario:

1.  Create event `EVT101` with 500 seats.
2.  Create booking for `CUST101`, event `EVT101`, 5 seats.
3.  Booking Service receives a generated booking ID (`BKG...`).
4.  Event Service returns a reservation ID (`RES...`).
5.  Booking Service stores the returned reservation ID.
6.  Event availability changes from 500 to 495.
7.  Retrieve booking by ID and retrieve all bookings.
8.  Cancel the booking.
9.  Event Service releases the reservation.
10. Booking status changes to `CANCELLED`.
11. Event availability returns from 495 to 500.

### 17.2 Negative scenarios exercised

The user also tested negative scenarios, including:

-   Duplicate cancellation.
-   Insufficient seat request.
-   Invalid event ID.
-   Event Service unavailable.
-   Invalid request validation, such as `seatCount = 0`.
-   Exception handling and error response behaviour.

One observed behaviour worth remembering:

-   Requesting 525 seats when only 500 were available resulted in HTTP
    500 from Booking Service.
-   Event Service's own response was 409.
-   `RestTemplate` threw for the downstream 409.
-   `EventServiceClient` wrapped it in a generic `RuntimeException`.
-   Booking Service's generic handler returned 500.
-   This was understood and intentionally not enhanced in the learning
    project.

### 17.3 Swagger

Springdoc dependency used:

``` xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.7.0</version>
</dependency>
```

Event Service Swagger UI:

``` text
http://localhost:8081/swagger-ui/index.html
```

OpenAPI JSON:

``` text
http://localhost:8081/v3/api-docs
```

Swagger UI was confirmed working for Event Service.

### 17.4 H2 console

H2 console was enabled in application properties. Each service had its
own in-memory H2 database.

An in-memory H2 database is generally reset when its owning application
process stops, unless a different persistence configuration is used.

------------------------------------------------------------------------

## 18. Important Interview Questions and Answers

### Q1. Why did you split the application into two microservices?

Event and reservation management belong to Event Service, while customer
booking management belongs to Booking Service. Each service owns its
data and exposes APIs for other services to interact with it. This
provides independent ownership and deployment boundaries.

### Q2. Why does Booking Service store `reservationId`?

Event Service generates and owns the reservation. Booking Service stores
the returned identifier so it can later ask Event Service to release the
correct reservation during cancellation.

### Q3. Why not create a JPA relationship between Booking and Event?

They belong to separate services and separate databases. A JPA
relationship is for entities managed within a persistence context, not
for entities owned by another microservice. Booking Service stores the
remote event's business ID instead.

### Q4. Why use DTOs?

DTOs separate the external API contract from internal persistence
entities. They allow request validation, control which fields are
exposed, and avoid leaking JPA relationships.

### Q5. Why use `RestTemplate`?

It provides synchronous HTTP communication between Spring applications.
Booking Service uses it to call Event Service's reservation, release,
and event retrieval endpoints.

### Q6. What happens when a downstream service returns 404 or 409?

With the default RestTemplate error handler, 4xx and 5xx responses
normally raise exceptions. The caller must handle or translate them. In
this project, exceptions were wrapped generically, which caused a
downstream 409 to become a 500 in Booking Service.

### Q7. Why use `@Transactional`?

It makes related database operations within one service atomic. For
example, Event Service updates available seats and persists the
reservation in one transaction.

### Q8. Does `@Transactional` work across both microservices?

No. The local transaction does not automatically span independent
services and databases. The project used a best-effort compensating
release if the Booking Service's local persistence failed after the
reservation succeeded.

### Q9. How did you prevent overbooking?

Event Service used pessimistic write locks while reading and updating
event availability inside a transaction. Concurrent reservation attempts
cannot both proceed using the same stale availability value.

### Q10. Why use custom exceptions?

They give business errors meaningful types and allow the global handler
to map them to appropriate HTTP statuses, such as 404 for missing
resources and 409 for conflicts.

### Q11. What is the difference between an exception and ApiError?

An exception is an internal Java object representing a failure. ApiError
is a DTO that structures the information returned to the API consumer.

### Q12. What is the role of `ResponseEntity`?

It represents the HTTP response and lets the application explicitly set
the response status, headers, and body.

### Q13. What is the difference between `@Component`, `@Service`, and `@Repository`?

All are Spring component stereotypes and register beans. `@Service`
communicates business-layer intent. `@Repository` communicates
persistence-layer intent and participates in persistence exception
translation. `@Component` is a general-purpose stereotype.

### Q14. What is the difference between `@PathVariable` and `@RequestParam`?

A path variable identifies a resource in the URL path. A query parameter
supplies filtering or optional query criteria.

### Q15. Does logging directly send logs to Kibana?

No. SLF4J sends log events to a configured logging implementation such
as Logback. A log collector and indexing pipeline are needed to make
those logs searchable in Elasticsearch/Kibana.

------------------------------------------------------------------------

## 19. Implementation Sequence --- Reusable Blueprint

For a similar Spring Boot microservice project, use this order:

1.  Define service responsibilities and API contracts.
2.  Create Spring Boot project and configure port/database.
3.  Create entities.
4.  Create enums.
5.  Create request and response DTOs.
6.  Add validation annotations.
7.  Create repositories and derived query methods.
8.  Implement service methods and business rules.
9.  Implement entity-to-DTO mapping.
10. Implement controllers and endpoint mappings.
11. Configure inter-service HTTP client if needed.
12. Test successful flows using Postman.
13. Test negative cases and edge conditions.
14. Add custom exceptions.
15. Add `ApiError`.
16. Add centralized `GlobalExceptionHandler`.
17. Test error status codes and response bodies.
18. Add Swagger/OpenAPI documentation.
19. Review logging, transactions, concurrency, and distributed failure
    limitations.

For a two-service workflow, implement and test the service that owns the
core resource first, then implement the calling service.

------------------------------------------------------------------------

## 20. Final Revision Sheet

### Architecture

-   Two independent Spring Boot services.
-   Event Service owns events, capacity, and reservations.
-   Booking Service owns customer bookings.
-   Separate databases; no cross-service database access.
-   REST communication through `RestTemplate`.

### Event Service

-   Event and Reservation entities.
-   Reservation status: `RESERVED`, `RELEASED`.
-   Pessimistic write locking protects seat availability.
-   Transactions keep seat changes and reservation persistence
    consistent.
-   Capacity cannot be reduced below already-reserved seats.

### Booking Service

-   Booking entity and status: `CONFIRMED`, `CANCELLED`.
-   Stores the remote `reservationId`.
-   Calls Event Service before saving a booking.
-   Calls Event Service to release seats during cancellation.
-   Uses a best-effort compensation if local persistence fails after
    remote reservation.

### REST communication

-   `RestTemplateConfig` creates a reusable `RestTemplate` bean.
-   `EventServiceClient` encapsulates remote calls.
-   `postForEntity()` for POST with a response body.
-   `getForEntity()` for GET with a response body.
-   `delete()` for DELETE.
-   Downstream 4xx/5xx responses normally throw exceptions.

### Exception handling

-   Custom exceptions extend `RuntimeException`.
-   `super(message)` invokes the parent constructor and stores the
    message.
-   `@RestControllerAdvice` centralizes controller exception handling.
-   `@ExceptionHandler` maps exception types.
-   `ApiError` defines a consistent error body.
-   `ResponseEntity` controls HTTP status and body.
-   `Map.of()` creates an immutable map; empty `Map.of()` represents no
    additional details.

### Most important concepts to explain confidently

1.  Microservice boundaries and database-per-service.
2.  DTO versus entity.
3.  Repository versus service versus controller.
4.  RestTemplate and synchronous HTTP communication.
5.  Constructor injection and Spring beans.
6.  `@Transactional` and pessimistic locking.
7.  Custom exceptions and global exception handling.
8.  Validation with `@Valid` and Bean Validation.
9.  Compensation and why local transactions do not span services.
10. Logging versus Kibana.

------------------------------------------------------------------------

**Project completion summary:** Both services were implemented, their
main end-to-end booking/cancellation flow was tested, negative scenarios
were exercised, and centralized exception handling was added and tested.
This project demonstrates practical Spring Boot layering, REST
integration, persistence, validation, transaction management,
concurrency control, and error handling.
