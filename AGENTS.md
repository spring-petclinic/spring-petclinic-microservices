# Working agreements

- **Scope:** Implement only what the task needs (the ticket's acceptance criteria when there is one). **Defer** unrelated cleanups and ideas to the report.
- **Plan first:** Before changing a public API, data schema, or module boundary, propose a **plan** with trade-offs and wait for approval.
- **Infra guard:** Treat **infra** files (Helm, Kubernetes, Terraform, Dockerfiles, env/secret configs, CI/CD pipelines) as read-only until approved: name the file and the reason first so its owner can be consulted.
- **Data hygiene:** Use synthetic placeholders in code, tests, and examples instead of real secrets, credentials, or client/patient data. Ask before adding a third-party dependency or external service.
- **Evidence:** Back every verification claim with `file:line`, a doc, or test/command output.
- **Decision log:** When a non-trivial choice is settled, offer the `decision-log` skill at the next natural pause (plan approved, before a commit or PR), batching every choice since the last log.
- **Report:** End every change with:
  - **Changes:** each modified file and how it serves the task.
  - **Deferred:** the cleanups and ideas set aside.
  - **Unverified:** checks, tests, or edge cases not run.

## PetClinic stack

PetClinic uses Java 17 and a multi-module Maven build. The Spring Boot services use Spring Cloud Config and Eureka for configuration and discovery. Spring Cloud Gateway serves the Vue.js frontend and routes API requests. The project also uses Resilience4j for circuit breakers, Spring AI for the chatbot, Micrometer Tracing with Zipkin, Prometheus and Grafana for metrics, and Spring Boot Admin. See [the project overview](README.md) and [the Maven build](pom.xml).

## Build and run with Docker

From the repository root, with Docker running, build the service images with the Maven wrapper. After Maven reports `BUILD SUCCESS`, start the stack. In PowerShell, run:

```powershell
.\mvnw.cmd clean install -PbuildDocker
docker compose up
```

On Linux or macOS, use `./mvnw clean install -PbuildDocker` for the first command.

## Verify the local stack

1. Leave Compose running. In a second terminal at the repository root, run `docker compose ps --all`. Check each service is running and that `config-server` and `discovery-server` report healthy. For an exited or unhealthy service, inspect `docker compose logs <service>`.
2. Open [PetClinic](http://localhost:8080/) and load the Owners page. Confirm the list loads successfully. This exercises the gateway route to the customers service.
3. For the PC-1 PR, record the Maven result, Compose service states, and what you observed on the Owners page. Identify which checks you performed yourself.
