# 04 · Hello, World! in Java — data

Project 02 kept the message in an in-memory H2 row that vanished with the process. Here the
message is **durable data** in PostgreSQL: the schema is versioned with Flyway migrations, the
rows outlive the application, and the storage survives restarts in Compose (named volume) and
in Kubernetes (PersistentVolumeClaim). You can also add new greetings, so there is finally
something worth keeping.

Still no framework: JDBC from the JDK, Flyway used as a plain library, and the JDK's HTTP server.

```
                 ┌──────────────── on startup ─────────────────┐
                 │ Flyway: V1__create_greeting.sql              │
                 │         V2__seed_hello_world.sql             │
                 └──────────────────────┬──────────────────────┘
GET  /          ─▶ HelloServer ─▶ GreetingRepository (JDBC) ─▶ PostgreSQL ─▶ volume / PVC
POST / "text"   ─▶
GET  /greetings ─▶
GET  /health    ─▶
```

## What's in the box

```
src/main/java/dev/cynicdog/hello/
  Hello.java                  # main(): migrate, print the latest greeting, serve
  Config.java                 # same YAML + ${VAR:default} loader as project 01
  Database.java               # url/user/password; migrate() runs Flyway; connect() opens a JDBC connection
  GreetingRepository.java     # three SQL statements: latest(), all(), add(text)
  Greetings.java              # normalize(): trims, refuses blank or over-long text
  HelloServer.java            # GET / (text), GET /greetings (one per line), POST / (text body), GET /health
src/main/resources/
  application.yaml            # db.url / db.user / db.password from DB_URL, DB_USER, DB_PASSWORD
  db/migration/V1__create_greeting.sql   # CREATE TABLE greeting ...
  db/migration/V2__seed_hello_world.sql  # INSERT 'Hello, World!'
src/test/java/dev/cynicdog/hello/
  GreetingsTest.java          # pure unit tests, no database
  GreetingRepositoryTest.java # Testcontainers: real PostgreSQL 18, 2 migrations, repository + HTTP round trip
build.gradle.kts              # Java 21; merges META-INF/services files so Flyway's plugins survive the fat jar
compose.yaml                  # postgres:18 with a named volume + the app
k8s/                          # Kustomize: StatefulSet + PVC, Secret, Deployment, Services
kind-config.yaml              # KIND cluster that exposes port 30080
```

## 1. Local process

You need a PostgreSQL to talk to. The quickest way is a throw-away container:

```bash
docker run -d --name pg -p 5432:5432 -e POSTGRES_DB=hello -e POSTGRES_USER=hello -e POSTGRES_PASSWORD=hello postgres:18

./gradlew test                     # unit tests run everywhere; the Testcontainers test needs Docker
./gradlew jar
java -jar build/libs/app.jar       # defaults: jdbc:postgresql://localhost:5432/hello, hello/hello
```

The first run prints:

```
Flyway applied 2 migration(s) to jdbc:postgresql://localhost:5432/hello
Hello, World!   (latest row in PostgreSQL table GREETING)
Serving on http://localhost:8080/  /greetings  /health  (Ctrl-C to stop)
```

Stop it and start it again: `Flyway applied 0 migration(s)`. Migrations run exactly once; the
table `flyway_schema_history` remembers which ones already did.

```bash
curl localhost:8080                                  # Hello, World!
curl -X POST -d 'Hello, Boss!' localhost:8080        # 201, stored
curl -X POST -d '   '          localhost:8080        # 400, Greetings.normalize refused it
curl localhost:8080                                  # Hello, Boss!
curl localhost:8080/greetings                        # both rows
curl localhost:8080/health                           # ok  (503 if the database is down)
```

Schema changes are new `V3__...sql` files, reviewed in a pull request like any other code. The
Java code never creates tables; `Database.migrate()` is the only thing that touches the schema.

`docker rm -f pg` when done; its data goes with it, because that container had no volume.

## 2. Containerized process (Compose)

```bash
docker compose up --build -d
docker compose logs hello
curl -X POST -d 'Hello, Boss!' localhost:8080

docker compose exec postgres psql -U hello -c 'select * from greeting'
docker compose exec postgres psql -U hello -c 'select version, description, success from flyway_schema_history'
```

Now prove the data is not inside the container:

```bash
docker compose down            # containers gone, volume "pgdata" kept
docker compose up -d
curl localhost:8080            # Hello, Boss!  -- still there
docker compose down -v         # -v removes the volume: next `up` starts from V1 again
```

The app depends on `postgres` with `condition: service_healthy`, so it only starts once
`pg_isready` succeeds. Both containers find each other by service name over Compose's network;
the app gets `DB_URL=jdbc:postgresql://postgres:5432/hello`.

## 3. Kubernetes (KIND + Kustomize)

No Helm this time: `kubectl apply -k` uses Kustomize, which is built into kubectl.

```bash
kind create cluster --name hello --config kind-config.yaml
kubectl apply -k k8s/
kubectl rollout status statefulset/postgres
kubectl rollout status deployment/hello
kubectl logs deploy/hello
curl localhost:30080
```

What was created, and why:

| Object | Role |
|--------|------|
| `Secret postgres-credentials-<hash>` | generated by `secretGenerator`; both the database and the app read user/password from it |
| `StatefulSet postgres` + `volumeClaimTemplates` | one pod with a stable name and its own 1Gi `PersistentVolumeClaim` |
| `Service postgres` (headless) | DNS name `postgres` used in `DB_URL` |
| `Deployment hello` | the app; startup, liveness and readiness probes all call `GET /health`, which runs a real query |
| `Service hello` (NodePort 30080) | reaches the app from your laptop |

Prove durability again, this time against the scheduler:

```bash
curl -X POST -d 'Hello, Boss!' localhost:30080
kubectl delete pod postgres-0            # the StatefulSet recreates it and re-attaches the same PVC
kubectl delete pod -l app=hello          # the Deployment recreates the app pod
kubectl rollout status deployment/hello
curl localhost:30080                      # Hello, Boss!
kubectl exec statefulset/postgres -- psql -U hello -c 'select * from greeting'
kubectl get pvc                           # data-postgres-0 is still Bound
```

Clean up: `kind delete cluster --name hello`.

## What to take away

* **State lives outside the process.** Containers and pods are disposable; volumes and
  PersistentVolumeClaims are not. Design so that killing any pod loses nothing.
* **Schema is code.** Flyway migrations are versioned files, applied once, recorded in the
  database. The application only reads and writes rows.
* **SQL is not scary.** Three statements in `GreetingRepository` do everything this service
  needs; the `?` placeholder is what keeps user input from becoming SQL.
* **Stateful workloads get StatefulSets.** Stable identity plus one claim per pod, as opposed to
  the interchangeable pods of a Deployment.
* **Secrets are injected, not written.** The same `secretKeyRef` pattern works whether the Secret
  comes from Kustomize on a laptop or from a vault in production.
* **Test against the real thing.** Testcontainers spins up PostgreSQL 18 for the test and throws
  it away; no H2 impersonating Postgres.
* **A fat jar has sharp edges.** Two libraries shipped a `META-INF/services` file with the same
  name; `build.gradle.kts` merges them. Frameworks' build plugins do this silently.
