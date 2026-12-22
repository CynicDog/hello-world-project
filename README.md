# Hello, World! — the cloud-native way

One sentence, "Hello, World!", shipped the way software is shipped today. Each numbered
directory is a small, complete Java project that takes the same message one step further into
a cloud-native setup: configuration, storage, networking, data, messaging, observability.

Every project runs in three shapes:

| Shape | Tooling | What you look at |
|-------|---------|------------------|
| Local process | `./gradlew`, `java -jar` | the console |
| Containers | `Dockerfile`, `docker compose up` | `docker compose logs` |
| Kubernetes | [KIND](https://kind.sigs.k8s.io/) + Helm or Kustomize | `kubectl logs` |

and every project has a GitHub Actions workflow that runs its tests on every push and pull
request and, on `main`, publishes its image to `ghcr.io/cynicdog/<image>`.

## The curriculum

| # | Project | The message is... | Cloud-native ideas covered |
|---|---------|-------------------|----------------------------|
| 01 | [configuration](01-hello-world-in-java-configuration/) | an **environment variable** | 12-factor config, immutable images, multi-stage Dockerfile, CI → GHCR, Helm, ConfigMap |
| 02 | [artifact](02-hello-world-in-java-artifact/) | a **row**, a **file**, an **object** | one env var selects the implementation, program-to-an-interface, volumes, S3-compatible object storage, Testcontainers |
| 03 | [networking](03-hello-world-in-java-networking/) | **fetched from another service** | service discovery by DNS, HttpClient, timeouts & fallbacks, health probes, Ingress, NetworkPolicy |
| 04 | [data](04-hello-world-in-java-data/) | a **durable row in PostgreSQL** | Flyway migrations, JDBC, Testcontainers, named volumes, StatefulSet + PVC, Secrets, Kustomize |
| 05 | [messaging](05-hello-world-in-java-messaging/) | an **event on a Kafka topic** | producers/consumers, consumer groups & partitions, scaling consumers, Testcontainers Kafka tests |
| 06 | [observability](06-hello-world-in-java-observability/) | **logged, counted and traced** | structured JSON logs, Prometheus metrics, OpenTelemetry traces, Grafana, Jaeger, probes |

Read them in order: each README assumes the previous one.

## Prerequisites

The quickest way is a **GitHub Codespace**: open this repository in one and `.devcontainer/`
gives you Java 21, Docker, `kind`, `kubectl` and `helm` ready to go (4 cores / 8 GB is enough).
Ports 8080, 8081, 3000, 9090, 16686 and 30080 are forwarded automatically.

On your own machine you need:

* Java 21 or newer (each project ships the Gradle 9 wrapper, nothing else to install)
* No application framework: every project is plain JDK code plus the one or two libraries its
  subject needs (a YAML parser, a JDBC driver, the Kafka client, ...). What a framework would
  hide is written out, so the code can be read top to bottom.
* Docker Desktop or any Docker engine with Compose v2
* For the Kubernetes steps: `kind`, `kubectl`, `helm`
* A GitHub account: the workflows push images to the GitHub Container Registry using the
  built-in `GITHUB_TOKEN`; make each package public once so clusters can pull it anonymously.

## Common shape of a project

```
0N-hello-world-in-java-<subject>/
  README.md             # the lesson: what, why, how to run it three ways
  build.gradle          # Groovy Gradle: Java 21 bytecode, JUnit; builds one runnable app.jar
  src/main, src/test    # the code, with a test that pins "Hello, World!"
  Dockerfile            # build with a JDK, run on a JRE as a non-root user
  compose.yaml          # the service plus whatever it needs (database, broker, ...)
  helm/ or k8s/         # Kubernetes manifests for a local KIND cluster
.github/workflows/
  java-image.yml        # reusable: gradle test → docker build → push to ghcr.io
  0N-<subject>.yml      # one per project, path-filtered
```

## Where to go next

Ideas for projects 07+: secrets management (External Secrets, Vault), GitOps delivery
(Argo CD / Flux with Kustomize overlays per environment), autoscaling (HPA on the metrics from
06), resilience (Resilience4j circuit breakers, chaos testing), a service mesh (Istio / Linkerd
mTLS instead of the NetworkPolicy from 03), serverless (Knative), and native images (GraalVM)
for faster cold starts.
