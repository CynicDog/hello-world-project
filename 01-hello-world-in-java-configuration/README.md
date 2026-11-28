# 01 · Hello, World! in Java — configuration

The same jar, the same message, three places to run it. The message is **never written in the
code**: it is *configuration*, injected from the outside as the OS environment variable
`HELLO_MESSAGE`. That is the first habit of cloud-native software: the artifact is immutable,
the environment tells it how to behave ([12-factor: config](https://12factor.net/config)).

```
HELLO_MESSAGE ──▶ application.yaml (${HELLO_MESSAGE:...}) ──▶ Config.get("hello.message") ──▶ println + GET /
```

No framework: this is JDK 21 plus one YAML parser. The 60 lines of `Config.java` do what
frameworks usually hide, so you can read exactly where the message comes from.

| Step | Where the process runs | Who sets `HELLO_MESSAGE` |
|------|------------------------|--------------------------|
| 1 | your shell | you, on the command line |
| 2 | a Docker container | `compose.yaml` → `environment:` |
| 3 | a Kubernetes pod in KIND | Helm `values.yaml` → ConfigMap → `envFrom` |

## What's in the box

```
src/main/java/dev/cynicdog/hello/
  Hello.java              # main(): load config, print the message, start the server
  Config.java             # reads application.yaml, resolves ${VAR:default} from the OS environment
  HelloServer.java        # the JDK's built-in HttpServer: GET / returns the message
src/main/resources/application.yaml   # hello.message: ${HELLO_MESSAGE:<fallback>}
src/test/.../ConfigTest.java          # asserts the message equals "Hello, World!"
src/test/.../HelloServerTest.java     # asserts GET / returns it
build.gradle.kts          # Java 21, JUnit 6; builds one runnable app.jar; the test task exports HELLO_MESSAGE
Dockerfile                # multi-stage: build with a JDK, run on a JRE as a non-root user
compose.yaml              # docker compose up → container with the env var set
helm/hello-world/         # Helm chart: ConfigMap + Deployment + Service
kind-config.yaml          # KIND cluster that exposes port 30080 on your laptop
```

## 1. Local process

```bash
./gradlew test            # green: the message arrived through the environment
./gradlew jar             # produces build/libs/app.jar (our classes + the YAML parser, ~330 KB)
HELLO_MESSAGE="Hello, World!" java -jar build/libs/app.jar
```

The first line printed is `Hello, World!`; then `curl localhost:8080`. Now run it **without** the variable and watch the fallback text
appear: the jar did not change, only its environment did.

How the test proves it: `build.gradle.kts` sets `environment("HELLO_MESSAGE", "Hello, World!")`
on the test JVM, and `ConfigTest` asserts both `System.getenv` and `Config` see that value. A
second test loads the same file with an *empty* environment and gets the fallback text.

## 2. Containerized process

```bash
docker compose up --build -d
docker compose logs hello        # Hello, World!
curl localhost:8080
docker compose down
```

The `Dockerfile` has two stages: the first compiles with a full JDK, the second ships only a
JRE, the jar and a non-root user. The image contains **no** message; `compose.yaml` injects it.

**CI** (`.github/workflows/01-configuration.yml`): on every push and pull request GitHub Actions
runs `./gradlew test`. On pushes to `main` it also builds the image and pushes it to
`ghcr.io/cynicdog/hello-world-configuration:latest` (and `:sha-<commit>`), using the
workflow's own `GITHUB_TOKEN`, so no secret needs to be configured.

> First time only: open the package on GitHub (Profile → Packages →
> `hello-world-configuration` → Package settings) and set its visibility to **Public**, so a
> KIND cluster can pull it without credentials.

## 3. Kubernetes (KIND + Helm)

```bash
kind create cluster --name hello --config kind-config.yaml
helm install hello ./helm/hello-world
kubectl rollout status deploy/hello-hello-world
kubectl logs deploy/hello-hello-world      # Hello, World!
curl localhost:30080
```

Follow the value: `values.yaml` `hello.message` → `templates/configmap.yaml` → the Deployment's
`envFrom.configMapRef` → the container sees `HELLO_MESSAGE`. Change it without touching the
image:

```bash
helm upgrade hello ./helm/hello-world --set hello.message="Hello, Boss!"
kubectl logs deploy/hello-hello-world      # a new pod, new message
```

(The pod restarts because the Deployment carries a `checksum/config` annotation that changes
whenever the ConfigMap changes.)

Clean up: `helm uninstall hello && kind delete cluster --name hello`.

## What to take away

* **Code vs. config.** The jar is built once and promoted unchanged through laptop, Docker and
  Kubernetes. Only the environment differs.
* **One mechanism, three carriers.** Shell variable, Compose `environment:`, Kubernetes
  ConfigMap: all end up as the same `HELLO_MESSAGE` the JVM reads.
* **Tests pin the contract.** The test fails if someone hard-codes the message or renames the
  variable.
