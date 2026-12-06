# 03 · Hello, World! in Java — networking

One service is never the whole story. Here "Hello, World!" is produced by **two** services:
`greeter` owns the message, `hello` is the one users talk to and must *find* and *call*
`greeter` over the network. Every environment answers the same three questions differently:
how does `hello` find `greeter` (discovery), who is allowed to reach whom (policy), and how does
traffic get in from outside (ingress).

```
                    GREETER_URL
 you ──▶ hello (:8080) ──────────▶ greeter (:8081) ──▶ "Hello, World!"
          │  HttpClient, 2 s timeout         ▲
          │  fallback if unreachable         │ only hello may connect (NetworkPolicy)
          ▼
    "Hello, World!"   or   "Hello, nobody! (greeter unreachable at ...)"
```

| Step | `hello` finds `greeter` at | Who gets in from outside |
|------|----------------------------|--------------------------|
| 1 local | `http://localhost:8081` (default) | both ports are on your laptop |
| 2 Compose | `http://greeter:8081` (Compose DNS) | only `hello`, via `ports:` |
| 3 Kubernetes | `http://hello-greeter:8081` (Service DNS) | only `hello`, via an Ingress |

As in projects 01 and 02 there is no framework: the JDK's `HttpServer` serves, the JDK's
`HttpClient` calls, and a copy of the 54-line `Config.java` reads `application.yaml`.

## What's in the box

```
settings.gradle, build.gradle          # one Gradle build, two Java programs (subprojects); shared setup in the root
greeter/                               # the upstream service, owns the message
  build.gradle                         # names the main class, exports GREETER_MESSAGE to the test
  src/main/java/dev/cynicdog/hello/
    Greeter.java                       # main() + serve(): GET /greeting -> the message, GET /health -> UP
    Config.java                        # application.yaml + ${VAR:default} (same as project 01)
  src/main/resources/application.yaml  # greeter.message: ${GREETER_MESSAGE:Hello, World!}, port 8081
  src/test/.../GreeterTest.java        # GET /greeting over a real socket == "Hello, World!"
hello/                                 # the user-facing service, asks greeter
  build.gradle                         # names the main class
  src/main/java/dev/cynicdog/hello/
    Hello.java                         # main() + serve(): GET /, GET /where, GET /health
    GreeterClient.java                 # HttpClient with timeout + fallback + WARN
    Config.java
  src/main/resources/application.yaml  # hello.greeter.url: ${GREETER_URL:http://localhost:8081}, port 8080
  src/test/.../HelloTest.java          # a stub server plays greeter; nobody on port 1 -> fallback
Dockerfile                               # ARG MODULE builds either service
compose.yaml                             # greeter (internal only) + hello (port 8080)
helm/hello-world/                        # 2 Deployments, 2 Services, Ingress, NetworkPolicy
kind-config.yaml                         # KIND node ready for ingress-nginx on ports 80/443
```

Both programs answer `GET /health` with `{"status":"UP"}`: that is what Kubernetes probes in
step 3.

## 1. Local processes

```bash
./gradlew test                       # 3 tests: greeter over HTTP, hello with a stub greeter, hello fallback
./gradlew jar                        # greeter/build/libs/app.jar and hello/build/libs/app.jar (~330 KB each)

java -jar greeter/build/libs/app.jar &      # listens on 8081
java -jar hello/build/libs/app.jar          # listens on 8080, calls http://localhost:8081
```

In another terminal:

```bash
curl localhost:8080          # Hello, World!
curl localhost:8080/where    # greeter is expected at http://localhost:8081
curl localhost:8081/greeting # Hello, World!   (talking to the upstream directly)
```

Now kill the greeter process and curl again: `Hello, nobody! (greeter unreachable at
http://localhost:8081)`, plus a `WARN` line on hello's stderr. The call has a 2-second
connect and request timeout (`hello.greeter.timeout-seconds` in `application.yaml`), so a *slow*
greeter cannot freeze hello either. That is the whole point of `GreeterClient`: a network call
is something that *can fail*, and the code says what happens when it does.

## 2. Containerized processes (Compose)

```bash
docker compose up --build -d
curl localhost:8080                 # Hello, World!
curl localhost:8081/greeting        # connection refused: greeter is NOT published to the host
docker compose stop greeter
curl localhost:8080                 # Hello, nobody! (greeter unreachable at http://greeter:8081)
docker compose start greeter
curl localhost:8080                 # Hello, World! again
docker compose down
```

Compose puts both containers on a private network where each service is a DNS name, so
`GREETER_URL=http://greeter:8081`. Only `hello` has a `ports:` entry: `greeter` is unreachable
from your laptop by construction.

**CI** (`.github/workflows/03-networking.yml`) tests the build once per image and pushes
`ghcr.io/cynicdog/hello-world-networking-greeter` and `...-hello` on pushes to `main`
(same `--build-arg MODULE=...` trick as above). Make both packages public on GitHub so KIND can pull them.

## 3. Kubernetes (KIND + Helm + ingress-nginx)

```bash
kind create cluster --name hello --config kind-config.yaml

# an ingress controller: the thing that turns an Ingress object into real routing
kubectl apply -f https://kind.sigs.k8s.io/examples/ingress/deploy-ingress-nginx.yaml
kubectl wait --namespace ingress-nginx --for=condition=ready pod \
  --selector=app.kubernetes.io/component=controller --timeout=120s

helm install hello ./helm/hello-world
kubectl get deploy,svc,ingress,networkpolicy

curl hello.localtest.me              # Hello, World!     (localtest.me always resolves to 127.0.0.1)
curl -H "Host: hello.localtest.me" localhost      # same thing, spelled out
```

What happened:

* **Discovery.** `hello` pods get `GREETER_URL=http://hello-greeter:8081`. `hello-greeter` is a
  ClusterIP Service; cluster DNS resolves it, and it load-balances over greeter pods.
* **Health.** Each Deployment has a liveness probe (restart me if I hang) and a readiness probe
  (only send me traffic when I am ready), both hitting `/health`. `kubectl describe pod` shows them.
* **Ingress.** The `Ingress` object says "Host `hello.localtest.me` → Service `hello-hello`".
  ingress-nginx, listening on the node's port 80 (mapped to your laptop by `kind-config.yaml`),
  does the routing. `greeter` has no Ingress: it stays internal.
* **Policy.** The `NetworkPolicy` allows ingress to greeter pods only from hello pods. Try it:
  `kubectl run probe --rm -it --image=curlimages/curl -- curl -m 3 http://hello-greeter:8081/greeting`.
  On a cluster whose network plugin enforces policies (Calico, Cilium) this times out. KIND's
  default plugin, kindnet, does **not** enforce NetworkPolicy, so there the call succeeds; the
  object is still worth having as a declared, reviewable statement of intent. To see it enforced,
  create the cluster with `networking.disableDefaultCNI: true` and install Calico or Cilium.

Watch the fallback in Kubernetes too:

```bash
kubectl scale deploy/hello-greeter --replicas=0 ; curl hello.localtest.me   # Hello, nobody! ...
kubectl scale deploy/hello-greeter --replicas=1 ; curl hello.localtest.me   # Hello, World!
```

Clean up: `helm uninstall hello && kind delete cluster --name hello`.

## What to take away

* **Discovery is DNS.** Laptop: `localhost`. Compose: the service name. Kubernetes: the Service
  name. The code only reads `GREETER_URL`.
* **Expose the edge, hide the rest.** `greeter` has no host port, no Ingress, and a NetworkPolicy.
  The attack surface is one service, not two.
* **Every remote call needs a timeout and a plan B.** Two seconds and a fallback message turn an
  outage into a degraded answer. `GreeterClient` is 40 lines and that is most of them.
* **Probes are the contract with the platform.** `/health` lets Kubernetes restart and route
  correctly without knowing anything about Java.
