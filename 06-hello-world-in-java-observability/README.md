# 06 · Hello, World! in Java — observability

A service that nobody can see into is a service nobody can run. This project takes the plain
"Hello, World!" endpoint and makes every request observable through the **three pillars**,
with no framework: a hand-written JSON logger, the Prometheus client library and the
OpenTelemetry SDK, wired together in `Hello.main`.

```
                 ┌─ log line   {"message":"Greeted","trace_id":...}  ──▶ stdout ──▶ docker logs / Loki / Elastic
GET /  ─▶ Greeter ─┼─ metrics    hello_greetings_total, hello_greet_duration_seconds ──▶ GET /metrics ──▶ Prometheus (pull) ──▶ Grafana
                 └─ span       "hello.greet" inside the "GET /" span ──▶ OTLP (push) ──▶ Jaeger
```

| Pillar | Question it answers | Here |
|--------|---------------------|------|
| Logs | *what happened?* | `JsonLog.java`: one JSON object per line, with `trace_id` |
| Metrics | *how much / how fast, over time?* | `Metrics.java`: Prometheus client → `/metrics` → Prometheus → Grafana |
| Traces | *where did this one request spend its time?* | `Tracing.java`: OpenTelemetry SDK → OTLP → Jaeger |

## What's in the box

```
src/main/java/dev/cynicdog/hello/
  Hello.java          # main(): build the three pillars, start the server, flush spans on exit
  Config.java         # application.yaml + ${VAR:default}, as in project 01
  JsonLog.java        # pillar 1: JSON lines to stdout, trace_id/span_id from the current span
  Metrics.java        # pillar 2: counter + histogram + JVM metrics, rendered as Prometheus text
  Tracing.java        # pillar 3: OpenTelemetry SDK: resource, OTLP exporter, batch processor
  Greeter.java        # the one method that is logged, counted and traced
  HelloServer.java    # JDK HttpServer: GET /  /slow  /metrics  /health; a SERVER span per request
src/main/resources/application.yaml   # HELLO_MESSAGE, PORT, OTLP_TRACES_ENDPOINT, OTLP_TRACES_ENABLED
src/test/...          # HelloServerTest (real server on a free port), JsonLogTest (escaping)
compose.yaml          # hello + Prometheus + Jaeger + Grafana
observability/
  prometheus.yml      # scrape hello:8080/metrics every 5 s
  grafana/provisioning/   # data sources (Prometheus, Jaeger) and dashboard provider
  grafana/dashboards/hello-world.json   # total, rate, p95 latency
load.sh               # curl loop to generate traffic
k8s/                  # Deployment with probes + scrape annotations, NodePort Service
```

`build.gradle.kts` uses the Shadow plugin instead of a plain `jar` task: the OpenTelemetry
exporter discovers its HTTP sender through `META-INF/services`, and Shadow *merges* those files
from every dependency into the one `app.jar`. Without that, tracing silently breaks.

## 1. Local process

```bash
./gradlew test shadowJar
HELLO_MESSAGE="Hello, World!" java -jar build/libs/app.jar
```

In another terminal:

```bash
curl localhost:8080/ ; curl localhost:8080/slow
curl -s localhost:8080/metrics | grep ^hello_
curl localhost:8080/health
```

You get:

```
hello_greetings_total 2.0
hello_greet_duration_seconds_count{slow="false"} 1
hello_greet_duration_seconds_count{slow="true"} 1
hello_greet_duration_seconds_bucket{slow="true",le="0.5"} 1
...
```

and the console shows **one JSON object per line** instead of free text (this is a real line):

```json
{"@timestamp":"2026-11-28T05:00:09.950383574Z","level":"INFO","service":"hello-world-observability","message":"Greeted","trace_id":"7ab43cb168eacd25c89a1c98a5128fd7","span_id":"c41948d43e33f396"}
```

`trace_id` and `span_id` are there because `log.info("Greeted")` ran inside the `hello.greet`
span (`Greeter.java`). Paste that `trace_id` into Jaeger (step 2) and you land on the exact
request. That link between a log line and a trace is the whole point of structured logging.

Without a collector running, the OpenTelemetry SDK prints `Failed to export N spans ...
Connection refused` every few seconds (plain text, from the SDK's own `java.util.logging`).
That is expected locally. Set `OTLP_TRACES_ENABLED=false` to keep the trace ids in the logs but
export nothing; the tests do that.

## 2. Compose: the full stack

```bash
docker compose up -d --build
./load.sh                 # leave it running
```

* **Grafana** <http://localhost:3000>: dashboard *Hello, World! observability*. Three panels:
  total greetings, greetings per second (`rate(hello_greetings_total[1m])`) and the p95 latency
  of `hello.greet` computed from `hello_greet_duration_seconds_bucket`, split by the `slow`
  label. `slow=true` sits around 0.4 s, `slow=false` near zero.
* **Prometheus** <http://localhost:9090>: *Status → Targets* shows `hello` being scraped. Try
  `rate(hello_greetings_total[1m])` in the query box. Prometheus **pulls**: the app never knows
  Prometheus exists, it only publishes a text page at `/metrics`.
* **Jaeger** <http://localhost:16686>: service `hello-world-observability`. Each trace has a
  `GET /slow` root span with a `hello.greet` child span, tagged `slow=true`. Traces are
  **pushed** by the app over OTLP (`OTLP_TRACES_ENDPOINT=http://jaeger:4318/v1/traces`).
* **Logs**: `docker compose logs hello | grep Greeted | head -1`. Pick its `trace_id` and paste
  it into the Jaeger search box.

## 3. Kubernetes

```bash
kind create cluster --name hello --config kind-config.yaml
kubectl apply -k k8s/
kubectl rollout status deploy/hello
curl localhost:30080/ ; curl -s localhost:30080/metrics | grep ^hello_
kubectl logs deploy/hello | tail -1       # JSON, ready for a log collector
```

What the manifests add compared to project 01:

* **Liveness and readiness probes** hit `/health`; Kubernetes restarts a stuck pod and keeps
  traffic away from one that is still starting.
* **Scrape annotations** (`prometheus.io/scrape`, `/path`, `/port`) on the pod. With
  [kube-prometheus-stack](https://github.com/prometheus-community/helm-charts/tree/main/charts/kube-prometheus-stack)
  installed, Prometheus discovers the pod by these annotations (or by a `ServiceMonitor`) and
  scrapes it with no further configuration.
* `OTLP_TRACES_ENDPOINT` points at an `otel-collector` Service. Kept honest: this project does
  not install Prometheus, Grafana, Jaeger or an OpenTelemetry Collector in KIND; the pod will log
  export errors until one exists. Running the backends is the platform team's job; emitting the
  signals in a standard shape is the application's job, and that is what this image does.

Clean up: `kind delete cluster --name hello`.

## What to take away

* **Instrument once, ship anywhere.** The code knows the Prometheus text format and
  OpenTelemetry, not Grafana or Jaeger. Swap Jaeger for Tempo or a vendor by changing one URL.
* **Metrics are pulled, traces are pushed, logs are written.** Three transports, three tools,
  joined by `service.name` and `trace_id`.
* **Histograms, not averages.** Buckets are published so p95 can be computed in Prometheus
  across many pods; an average would hide the slow requests.
* **Health is an API.** `/health` is an endpoint the platform calls; the app decides what
  "healthy" means.
* **Shut down cleanly.** The shutdown hook flushes the span buffer; without it the last traces
  of every deployment vanish.
