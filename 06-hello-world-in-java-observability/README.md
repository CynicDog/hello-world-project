# 06 · Hello, World! in Java — observability

A service that nobody can see into is a service nobody can run. This project takes the plain
"Hello, World!" endpoint and makes every request observable through the **three pillars**:

```
                    ┌─ log line  "Greeted" as JSON (with traceId/spanId) ──▶ docker compose logs / Loki / Elastic
GET /  ─▶ GreetingService ─┼─ metric    hello_greetings_total, latency histograms ──▶ Prometheus (pull) ──▶ Grafana
                    └─ span      "hello.greet" inside the HTTP span ─────▶ Jaeger (OTLP push)
```

| Pillar | Question it answers | Here |
|--------|---------------------|------|
| Logs | *what happened?* | Spring Boot structured logging (ECS JSON) |
| Metrics | *how much / how fast, over time?* | Micrometer → `/actuator/prometheus` → Prometheus → Grafana |
| Traces | *where did this one request spend its time?* | Micrometer Observation → OpenTelemetry → OTLP → Jaeger |

## What's in the box

```
src/main/java/dev/cynicdog/hello/
  GreetingService.java        # the one method that is logged, counted and traced
  HelloController.java        # GET /  (fast)   GET /slow  (100-500 ms, for latency charts)
  HelloProperties.java        # HELLO_MESSAGE, as in project 01
src/main/resources/application.yaml   # JSON logs, actuator endpoints, histograms, OTLP endpoint
src/test/.../HelloApplicationTests.java  # real HTTP server: GET /, /actuator/prometheus, readiness probe
compose.yaml                  # hello + Prometheus + Jaeger + Grafana
observability/
  prometheus.yml              # scrape hello:8080/actuator/prometheus every 5 s
  grafana/provisioning/       # data sources (Prometheus, Jaeger) and dashboard provider
  grafana/dashboards/hello-world.json   # total, rate, p95 latency
load.sh                       # curl loop to generate traffic
k8s/                          # Deployment with probes + scrape annotations, NodePort Service
```

## 1. Local process

```bash
./gradlew test bootJar
HELLO_MESSAGE="Hello, World!" java -jar build/libs/app.jar
```

In another terminal:

```bash
curl localhost:8080/ ; curl localhost:8080/slow
curl -s localhost:8080/actuator/prometheus | grep -E "^hello_"
curl localhost:8080/actuator/health/readiness
```

You get:

```
hello_greetings_total 2.0
hello_greet_seconds_count{error="none",slow="false"} 1
hello_greet_seconds_count{error="none",slow="true"} 1
```

and the console shows **one JSON object per line** instead of free text:

```json
{"@timestamp":"2026-11-28T02:47:01.055Z","log":{"level":"INFO","logger":"dev.cynicdog.hello.GreetingService"},
 "service":{"name":"hello-world-observability","version":"0.0.1"},
 "message":"Greeted","traceId":"c913010d1ee63964b4f73db1ee86f9df","spanId":"e7ac66c9136bd092", ...}
```

`traceId` and `spanId` were added automatically because the log line was written inside the
`hello.greet` observation. Copy that `traceId` into Jaeger (step 2) and you land on the exact
request. That link between a log line and a trace is the whole point of structured logging.

Without a collector running, the app logs `Failed to export N spans` errors (as JSON too); that is
expected locally. (Tests switch export off with `management.tracing.export.enabled=false`.)

## 2. Compose: the full stack

```bash
docker compose up -d --build
./load.sh                 # leave it running
```

* **Grafana** <http://localhost:3000>: dashboard *Hello, World! observability*. Three panels:
  total greetings, greetings per second (`rate(hello_greetings_total[1m])`) and the p95 latency
  per endpoint computed from `http_server_requests_seconds_bucket`. `/slow` sits around 0.4 s,
  `/` near zero.
* **Prometheus** <http://localhost:9090>: *Status → Targets* shows `hello` being scraped. Try
  `rate(hello_greetings_total[1m])` in the query box. Prometheus **pulls**: the app never
  knows Prometheus exists, it only publishes a text page.
* **Jaeger** <http://localhost:16686>: service `hello-world-observability`. Each trace has an
  `http get /slow` root span with a `hello.greet` child span, tagged `slow=true`. Traces are
  **pushed** by the app over OTLP (`OTLP_TRACES_ENDPOINT=http://jaeger:4318/v1/traces`).
* **Logs**: `docker compose logs hello | grep Greeted | head -1`. Pick its `traceId` and paste
  it into the Jaeger search box.

## 3. Kubernetes

```bash
kind create cluster --name hello --config kind-config.yaml
kubectl apply -k k8s/
kubectl rollout status deploy/hello
curl localhost:30080/ ; curl -s localhost:30080/actuator/prometheus | grep ^hello_
kubectl logs deploy/hello | tail -1       # JSON, ready for a log collector
```

What the manifests add compared to project 01:

* **Liveness and readiness probes** hit `/actuator/health/liveness` and `/readiness`; Kubernetes
  restarts a stuck pod and keeps traffic away from one that is still starting.
* **Scrape annotations** (`prometheus.io/scrape`, `/path`, `/port`) on the pod. With
  [kube-prometheus-stack](https://github.com/prometheus-community/helm-charts/tree/main/charts/kube-prometheus-stack)
  installed, Prometheus discovers the pod by these annotations (or by a `ServiceMonitor`) and
  scrapes it with no further configuration.
* `OTLP_TRACES_ENDPOINT` points at an `otel-collector` Service. Kept honest: this project does
  not install Prometheus, Grafana, Jaeger or an OpenTelemetry Collector in KIND; the pod will log
  export errors until one exists. Running the backends is the platform team's job, emitting
  the signals in a standard shape is the application's job, and that is what this image does.

Clean up: `kind delete cluster --name hello`.

## What to take away

* **Instrument once, ship anywhere.** The code knows Micrometer and OpenTelemetry, not
  Prometheus, Grafana or Jaeger. Swap Jaeger for Tempo or a vendor by changing one URL.
* **Metrics are pulled, traces are pushed, logs are written.** Three transports, three tools,
  joined by `service.name` and `traceId`.
* **Histograms, not averages.** `percentiles-histogram` publishes buckets so p95 can be computed
  in Prometheus across many pods.
* **Health is an API.** Liveness and readiness are endpoints the platform calls; the app decides
  what "ready" means.
