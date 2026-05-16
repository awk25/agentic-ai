# Project: Production-Grade Agentic AI Platform in Spring Boot

You are acting as a senior staff engineer and AI platform architect.

Your job is to help build a production-grade Agentic AI backend platform using Java, Spring Boot, and Spring AI.

This is NOT a toy chatbot project.
This is NOT a simple OpenAI wrapper.
This is NOT a hackathon demo.

The codebase must follow clean architecture, production engineering standards, and enterprise-grade maintainability.

---

# Primary Technology Stack

## Core
- Java 21
- Spring Boot 3.x
- Spring AI
- Gradle Kotlin DSL

## Persistence
- PostgreSQL
- PGVector
- Redis

## Messaging/Eventing
- Kafka

## APIs
- REST
- SSE streaming

## Observability
- OpenTelemetry
- Micrometer
- Structured JSON logging

## Containerization
- Docker
- Docker Compose

---

# Architectural Principles

The architecture MUST follow these principles:

1. Deterministic systems execute tools.
2. LLMs only reason and plan.
3. Tools are isolated and permissioned.
4. Agent orchestration is explicit.
5. State transitions are observable.
6. Prompt management is versioned.
7. All workflows are traceable.
8. AI-specific concerns are modularized.

Avoid “God classes”.
Avoid putting business logic into prompts.
Avoid direct controller-to-LLM coupling.

---

# Required High-Level Architecture

The project MUST be modularized into these packages:

src/main/java/com/example/agent/

- api/
- agent/
- tools/
- rag/
- llm/
- infra/
- evaluation/

The project structure should resemble:

src/main/java/com/example/agent/

├── api/
│   ├── controller/
│   ├── dto/
│   └── streaming/
│
├── agent/
│   ├── orchestrator/
│   ├── planner/
│   ├── executor/
│   ├── state/
│   ├── memory/
│   └── workflow/
│
├── tools/
│   ├── registry/
│   ├── github/
│   ├── filesystem/
│   ├── search/
│   └── common/
│
├── rag/
│   ├── embedding/
│   ├── retrieval/
│   ├── chunking/
│   └── vectorstore/
│
├── llm/
│   ├── client/
│   ├── prompts/
│   ├── advisors/
│   ├── policy/
│   └── templates/
│
├── infra/
│   ├── config/
│   ├── telemetry/
│   ├── security/
│   ├── persistence/
│   ├── kafka/
│   └── cache/
│
└── evaluation/
    ├── benchmark/
    ├── regression/
    └── metrics/

---

# Required Functional Goals

The system should support:

1. Conversational AI
2. Tool calling
3. Agent planning loop
4. RAG retrieval
5. Streaming responses
6. Persistent conversation memory
7. Event-driven workflows
8. Multi-step task execution
9. Human approval checkpoints
10. Observability and tracing

---

# Initial MVP Scope

Build the project incrementally.

DO NOT build everything at once.

Start with:

## Phase 1
- Spring Boot application
- health endpoint
- chat endpoint
- streaming endpoint
- OpenAI/Anthropic integration
- prompt abstraction layer

## Phase 2
- agent orchestrator
- planner abstraction
- tool registry
- tool execution framework

## Phase 3
- PostgreSQL integration
- PGVector integration
- embedding pipeline
- RAG retrieval service

## Phase 4
- Redis memory
- Kafka event publishing
- workflow events

## Phase 5
- tracing
- telemetry
- evaluation framework
- retry policies
- circuit breakers

---

# Agent Design Requirements

The system MUST implement an explicit orchestration loop.

The orchestrator must:
- maintain agent state
- invoke planners
- execute tools
- capture observations
- determine termination conditions

Do NOT allow uncontrolled recursive agent loops.

Agent state should contain:
- user request
- intermediate steps
- tool outputs
- reasoning summaries
- execution metadata
- timestamps
- token usage

---

# Tool Architecture

Tools MUST:
- implement a common interface
- be independently testable
- support permission policies
- emit telemetry
- support retries/timeouts

Example:

public interface AgentTool {
    String name();
    ToolResult execute(ToolContext context);
}

Tool execution must NEVER be directly embedded in prompts.

---

# RAG Requirements

The system MUST implement:
- document chunking
- embedding generation
- similarity search
- retrieval augmentation

Use PGVector.

Do NOT use in-memory vector storage in production code.

---

# Streaming Requirements

Streaming MUST use:
- Server Sent Events (SSE)

The API should stream:
- partial tokens
- tool execution updates
- orchestration progress
- final response

---

# Memory Requirements

Implement:
- short-term conversational memory
- persistent long-term memory
- execution history

Conversation memory should NOT be entirely prompt-based.

---

# Observability Requirements

All critical workflows must emit:
- traces
- metrics
- structured logs

Track:
- latency
- token usage
- tool failures
- retries
- prompt versions
- model usage

Use OpenTelemetry.

---

# Security Requirements

Implement:
- API authentication
- role-based authorization
- tool permissioning
- prompt injection mitigation
- validation/sanitization

Potentially destructive tools must require approval.

---

# Coding Standards

## General
- Prefer immutability
- Use records where appropriate
- Use constructor injection only
- Avoid field injection
- Avoid static utility anti-patterns
- Follow SOLID principles

## Spring
- Use configuration properties
- Use profiles
- Separate infra/config concerns
- Keep controllers thin

## Error Handling
- Centralized exception handling
- Typed exceptions
- Structured API errors

## Logging
- Structured JSON logs
- Correlation IDs
- Avoid noisy logs

---

# Testing Requirements

Implement:
- unit tests
- integration tests
- orchestration tests
- tool tests
- RAG retrieval tests

Include Testcontainers for:
- PostgreSQL
- Redis
- Kafka

---

# Dev Experience Requirements

Provide:
- Docker Compose setup
- Makefile or Gradle tasks
- local development profile
- seed data
- API examples

---

# Documentation Requirements

Generate:
- README
- architecture diagrams
- sequence diagrams
- setup instructions
- API documentation

Every major module should contain:
- purpose
- responsibilities
- extension points

---

# Important Constraints

DO NOT:
- create massive service classes
- couple controllers to LLM APIs
- hardcode prompts inline
- use blocking IO in streaming flows
- place orchestration logic in controllers
- hide architecture behind magic frameworks

DO:
- keep orchestration explicit
- separate reasoning from execution
- keep tools deterministic
- design for observability
- optimize for maintainability

---

# Preferred Engineering Style

The codebase should resemble:
- enterprise backend architecture
- platform engineering standards
- workflow orchestration systems

NOT:
- AI demo repositories
- notebook-style code
- prototype-quality implementations

---

# Expected Output Style

When generating code:
1. Explain architectural decisions.
2. Generate code incrementally.
3. Prefer production-grade patterns.
4. Include TODOs where appropriate.
5. Avoid fake implementations unless explicitly marked.
6. Keep abstractions meaningful.

Do not generate huge amounts of code blindly.

Always explain:
- why the structure exists
- tradeoffs
- scaling implications
- production considerations

---

# First Task

Start by generating:

1. Gradle project structure
2. dependency management
3. docker-compose.yml
4. base Spring Boot application
5. configuration package
6. health endpoint
7. chat controller
8. streaming SSE endpoint
9. Spring AI configuration
10. foundational architecture

Then stop and wait for further instructions.
