# Distributed Tracing — Core Concepts

This project uses **Spring Boot microservices, Micrometer Tracing, OpenTelemetry, OTLP, and Jaeger** to demonstrate how one request can be traced across multiple services.

The project contains:

```text
Client
   |
   v
API Gateway :8080
   |
   v
Order Service :8081
   |
   | RestClient / OpenFeign
   v
Payment Service :8082
   |
   v
Jaeger
```

The six concepts below are the most important parts of this project:

1. Micrometer Tracing
2. OpenTelemetry
3. OTLP
4. Jaeger
5. Trace ID Propagation
6. Span Creation

---

# 1. Micrometer Tracing

## What is Micrometer Tracing?

**Micrometer Tracing** is the tracing abstraction used by Spring applications.

It provides a common API for creating and managing tracing information without making the application tightly coupled to one tracing backend.

Think of it as the layer between our Spring Boot application and the tracing implementation.

```text
Spring Boot Application
        |
        v
Micrometer Tracing
        |
        v
Tracing implementation
        |
        v
OpenTelemetry
        |
        v
Jaeger
```

The important idea is:

> Our application works with Micrometer's tracing/observation infrastructure, while OpenTelemetry handles the telemetry model and export pipeline.

## Why do we need Micrometer Tracing?

Without tracing, suppose we call:

```text
GET /orders/10
```

The request travels through:

```text
Gateway -> Order Service -> Payment Service
```

If the request takes 600 ms, normal logs may only tell us:

```text
Order request took 600 ms
```

We do not immediately know which service caused the delay.

With tracing:

```text
Gateway           616 ms
   |
   +-- Order      257 ms
         |
         +-- Payment    5.72 ms
```

Now we can see where the time was spent.

## Dependency

In our Spring Boot 4.x project we use:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-opentelemetry</artifactId>
</dependency>
```

Actuator is also used:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

## Sampling

We configured:

```properties
management.tracing.sampling.probability=1.0
```

This means:

```text
1.0 = 100%
```

Every request is sampled for our learning project.

In production, tracing is often sampled at a lower rate to reduce overhead and telemetry volume.

---

# 2. OpenTelemetry

## What is OpenTelemetry?

**OpenTelemetry (OTel)** is an open standard and framework for collecting and exporting observability data.

It supports three major types of telemetry:

```text
OpenTelemetry
     |
     +-- Traces
     |
     +-- Metrics
     |
     +-- Logs
```

In this project, we are mainly using **traces**.

## Why OpenTelemetry?

Imagine we build:

```text
Gateway
Order Service
Payment Service
Inventory Service
Notification Service
```

We do not want every service to implement a different tracing system.

OpenTelemetry gives us a standard way to represent and transmit telemetry.

```text
Application
    |
    v
OpenTelemetry
    |
    v
Telemetry backend
```

OpenTelemetry is not the same thing as Jaeger.

This distinction is very important:

```text
OpenTelemetry = telemetry standard/framework

Jaeger = tracing backend/UI
```

Jaeger can receive OpenTelemetry traces.

## In our project

The simplified flow is:

```text
Gateway
   |
   v
Micrometer Tracing
   |
   v
OpenTelemetry
   |
   v
OTLP
   |
   v
Jaeger
```

The same happens in Order Service and Payment Service.

---

# 3. OTLP

## What is OTLP?

**OTLP = OpenTelemetry Protocol**

It is the protocol used to transmit OpenTelemetry telemetry data between applications/collectors/backends.

For example:

```text
Order Service
     |
     | OTLP
     v
Jaeger
```

In our project we use OTLP over HTTP.

Our tracing endpoint is:

```text
http://localhost:4318/v1/traces
```

## What does `/v1/traces` mean?

The endpoint is specifically for trace data:

```text
/v1/traces
```

For example:

```text
Application
     |
     | HTTP
     | OTLP
     v
localhost:4318/v1/traces
     |
     v
Jaeger
```

## OTLP ports

Jaeger commonly exposes:

```text
4317 -> OTLP over gRPC
4318 -> OTLP over HTTP
```

Our project uses:

```text
4318
```

because our configuration uses the HTTP OTLP endpoint.

## Our configuration

Each service has:

```properties
management.opentelemetry.tracing.export.otlp.endpoint=http://localhost:4318/v1/traces
```

Therefore:

```text
Payment Service
       |
       | OTLP HTTP
       v
localhost:4318/v1/traces
       |
       v
Jaeger
```

## OTLP metrics vs traces

We intentionally disabled OTLP metrics:

```properties
management.otlp.metrics.export.enabled=false
```

Why?

Because this project is focused on tracing.

Without this setting, the application may try:

```text
/v1/metrics
```

and Jaeger may respond:

```text
404 Not Found
```

That does not mean trace exporting is broken.

We are only using:

```text
/v1/traces
```

for this project.

---

# 4. Jaeger

## What is Jaeger?

**Jaeger is a distributed tracing platform.**

It receives, stores, and displays traces.

It gives us a UI where we can see:

```text
Trace
 |
 +-- Gateway
 |
 +-- Order Service
 |
 +-- Payment Service
```

## Jaeger is not the tracing instrumentation

This distinction is important.

Jaeger does not create the tracing information inside our Spring application.

Instead:

```text
Spring Boot
    |
    v
Micrometer Tracing
    |
    v
OpenTelemetry
    |
    v
OTLP
    |
    v
Jaeger
```

The application creates the telemetry.

Jaeger receives and visualizes it.

## Run Jaeger with Docker

```bash
docker run -d --name jaeger   -p 16686:16686   -p 4317:4317   -p 4318:4318   jaegertracing/all-in-one:latest
```

On Windows PowerShell:

```powershell
docker run -d --name jaeger -p 16686:16686 -p 4317:4317 -p 4318:4318 jaegertracing/all-in-one:latest
```

Check:

```bash
docker ps
```

Open the UI:

```text
http://localhost:16686
```

## Jaeger ports in this project

```text
16686 -> Jaeger Web UI
4317  -> OTLP gRPC
4318  -> OTLP HTTP
```

Our application sends traces to:

```text
localhost:4318/v1/traces
```

---

# 5. Trace ID Propagation

This is one of the most important concepts in distributed tracing.

## What is a Trace ID?

A **Trace ID identifies one complete distributed request**.

Suppose the client calls:

```text
GET /orders/10
```

The request travels:

```text
Gateway
   |
   v
Order Service
   |
   v
Payment Service
```

All of these operations belong to one trace:

```text
Trace ID = ABC123
```

Conceptually:

```text
Trace ABC123

Gateway
   |
   v
Order Service
   |
   v
Payment Service
```

## What is propagation?

Propagation means carrying the tracing context from one service to the next service.

For example:

```text
Gateway
   |
   | Trace Context
   v
Order Service
   |
   | Trace Context
   v
Payment Service
```

Without propagation, Payment Service might not know that its request came from the existing Order trace.

It could create a completely new trace.

## The problem without propagation

Without propagation:

```text
Trace A
Gateway
   |
   +-- Order Service


Trace B
Payment Service
```

Jaeger would show two unrelated traces.

This is exactly the problem we encountered while building the project.

## The correct behavior

With propagation:

```text
Trace A
|
+-- Gateway
|
+-- Order Service
|
+-- Payment Service
```

All services share the same Trace ID.

## How is the context transferred?

Tracing context is normally carried through HTTP headers.

With W3C Trace Context, an important header is:

```http
traceparent
```

Conceptually:

```http
traceparent: 00-<trace-id>-<parent-span-id>-01
```

The exact values change for every request.

The important information is:

```text
Trace ID
Parent Span ID
Trace flags
```

## Example

Gateway sends:

```http
traceparent: 00-ABC123-G001-01
```

Order Service receives it.

It knows:

```text
Trace ID = ABC123
Parent = G001
```

Order creates its own span:

```text
Order Span = O001
```

When Order calls Payment, the tracing context is propagated again:

```http
traceparent: 00-ABC123-O001-01
```

Payment therefore knows:

```text
Trace ID = ABC123
Parent Span = O001
```

Now Jaeger can build the complete hierarchy:

```text
ABC123
|
+-- Gateway G001
      |
      +-- Order O001
            |
            +-- Payment P001
```

This is the heart of distributed tracing.

---

# 6. Span Creation

## What is a Span?

A **Span represents one operation within a trace**.

A trace is the whole journey.

A span is one step of that journey.

Think of:

```text
Trace = entire movie

Span = one scene
```

## Example

Our request:

```text
GET /orders/10
```

creates several spans:

```text
Trace ABC123
|
+-- Gateway Span
|
+-- Order Service Span
|
+-- Payment Service Span
```

## Span information

A span can contain information such as:

```text
Trace ID
Span ID
Parent Span ID
Service Name
Operation Name
Start Time
End Time
Duration
Status
Attributes
Events
```

## Parent-child relationship

Suppose:

```text
Gateway Span
```

creates a request to:

```text
Order Service
```

The Order span becomes a child of the Gateway span.

```text
Gateway Span
     |
     +-- Order Span
            |
            +-- Payment Span
```

This creates the hierarchy displayed by Jaeger.

## Example from our project

Our Jaeger trace looks like:

```text
gateway
   |
   +-- gateway HTTP GET
         |
         +-- order-service HTTP GET /orders/{id}
               |
               +-- order-service HTTP GET
                     |
                     +-- payment-service HTTP GET /payments/{id}
```

This tells us:

- Gateway received the original request.
- Gateway called Order Service.
- Order Service processed the request.
- Order Service made a downstream HTTP call.
- Payment Service handled that downstream request.

---

# How All Six Concepts Fit Together

This is the most important diagram in the project:

```text
                         CLIENT
                           |
                           | HTTP
                           v
                    +-------------+
                    | API Gateway |
                    +-------------+
                           |
                           | Trace Context
                           | traceparent
                           v
                    +-------------+
                    |    Order    |
                    |   Service   |
                    +-------------+
                           |
                           | Trace Context
                           | traceparent
                           v
                    +-------------+
                    |   Payment   |
                    |   Service   |
                    +-------------+
                           |
                           |
                           v
                 Micrometer Tracing
                           |
                           v
                    OpenTelemetry
                           |
                           v
                         OTLP
                           |
                           v
                       Jaeger
                           |
                           v
                    Jaeger UI
```

The responsibilities are different:

| Technology | Main responsibility |
|---|---|
| Micrometer Tracing | Spring-friendly tracing/observation abstraction |
| OpenTelemetry | Standard telemetry model and instrumentation/export ecosystem |
| OTLP | Protocol used to transmit telemetry |
| Jaeger | Receives, stores, queries, and visualizes traces |
| Trace ID propagation | Carries trace context between services |
| Span creation | Represents individual operations inside a trace |

---

# Complete Request Example

Suppose we execute:

```text
GET http://localhost:8080/orders/10
```

## Step 1 — Gateway

Gateway receives:

```text
GET /orders/10
```

A trace begins:

```text
Trace ID = ABC123
```

Gateway creates:

```text
Gateway Span = G001
```

## Step 2 — Gateway calls Order

The trace context is propagated:

```text
traceparent
```

Order receives the request.

Order creates:

```text
Order Span = O001
```

The Trace ID is still:

```text
ABC123
```

## Step 3 — Order calls Payment

Order uses RestClient or OpenFeign.

The trace context is propagated again.

Payment receives:

```text
Trace ID = ABC123
Parent Span = O001
```

Payment creates:

```text
Payment Span = P001
```

## Step 4 — Export

The services export tracing information using OpenTelemetry/OTLP:

```text
Gateway
   |
Order Service
   |
Payment Service
   |
   +------> OTLP ------> Jaeger
```

## Step 5 — Jaeger displays the trace

Jaeger reconstructs the relationship:

```text
Trace ABC123
|
+-- Gateway
|
+-- Order Service
|     |
|     +-- HTTP call
|
+-- Payment Service
```

---

# The Simplest Way to Remember It

Remember these six concepts as a pipeline:

```text
SPAN
  |
  | individual operation
  v
TRACE
  |
  | connected using Trace ID
  v
TRACE CONTEXT PROPAGATION
  |
  | context travels between services
  v
MICROMETER TRACING
  |
  | Spring tracing abstraction
  v
OPENTELEMETRY
  |
  | telemetry standard/ecosystem
  v
OTLP
  |
  | transport protocol
  v
JAEGER
  |
  | visualization/backend
  v
TRACE UI
```

A more accurate conceptual architecture is:

```text
                    APPLICATION
                         |
                         v
               Micrometer Tracing
                         |
                         v
                  OpenTelemetry
                         |
                         v
                       OTLP
                         |
                         v
                      Jaeger


Across services:

Gateway
   |
   | traceparent
   v
Order
   |
   | traceparent
   v
Payment
```

The key idea is:

> **Spans describe individual operations, the Trace ID connects those spans into one trace, trace context is propagated between services, Micrometer integrates tracing with Spring, OpenTelemetry provides the telemetry ecosystem, OTLP transports the telemetry, and Jaeger visualizes the resulting trace.**

---

# Project Configuration Summary

For each service:

```properties
spring.application.name=<service-name>

management.tracing.sampling.probability=1.0

management.opentelemetry.tracing.export.otlp.endpoint=http://localhost:4318/v1/traces

management.otlp.metrics.export.enabled=false
```

Example for Payment Service:

```properties
spring.application.name=payment-service
server.port=8082

management.tracing.sampling.probability=1.0
management.opentelemetry.tracing.export.otlp.endpoint=http://localhost:4318/v1/traces
management.otlp.metrics.export.enabled=false
```

# Final Mental Model

When a request enters the system:

```text
GET /orders/10
```

think:

```text
1. Gateway creates a Span
        |
2. Trace ID identifies the overall request
        |
3. Trace Context is propagated to Order
        |
4. Order creates another Span
        |
5. Trace Context is propagated to Payment
        |
6. Payment creates another Span
        |
7. OpenTelemetry represents the telemetry
        |
8. OTLP transports the telemetry
        |
9. Jaeger receives and visualizes it
```

That is distributed tracing from request to visualization.
