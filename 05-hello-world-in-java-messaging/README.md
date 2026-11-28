# 05 · Hello, World! in Java — messaging

In project 03 one service *calls* another and waits for the answer. Here nobody waits. A
**producer** drops "Hello, World!" into a Kafka topic and moves on; a **consumer** picks it up
whenever it is ready. The two never talk to each other, do not need to run at the same time, and
you can add consumers to share the work. This is *event-driven* or *asynchronous* communication,
and it is how most cloud systems decouple their parts.

```
                       topic "greetings" (3 partitions)
 producer ──publish──▶ ┌──────────┐ ┌──────────┐ ┌──────────┐ ──▶ consumer (replica 1)
 (POST / or heartbeat) │ part. 0  │ │ part. 1  │ │ part. 2  │ ──▶ consumer (replica 2)
                       └──────────┘ └──────────┘ └──────────┘ ──▶ consumer (replica 3)
                                   Kafka broker (KRaft)        group "hello-consumers"
```

No framework: each application is JDK 21, the official `kafka-clients` library used directly,
a YAML parser for `application.yaml`, and the JDK's built-in `HttpServer`. The producer is a
`KafkaProducer` plus a `ScheduledExecutorService`; the consumer is a `KafkaConsumer` in a
`poll()` loop on its own thread. That is all a Kafka client ever is.

## What's in the box

```
settings.gradle.kts, build.gradle.kts   # one Gradle build, two applications (shared settings in the root)
producer/
  build.gradle.kts                      # just names the main class
  src/main/java/dev/cynicdog/hello/
    Producer.java             # main(): send at startup, every N seconds, and on POST /
    GreetingProducer.java     # KafkaProducer: properties (acks=all, String serializers), send(), close()
    Config.java               # same YAML + ${VAR:default} loader as project 01
  src/main/resources/application.yaml   # bootstrap servers, topic, message, interval
  src/test/...GreetingProducerTest      # no broker: the library's MockProducer
  src/test/...GreetingProducerKafkaTest # Testcontainers: real broker, reads the record back
consumer/
  src/main/java/dev/cynicdog/hello/
    Consumer.java             # main(): start the loop, GET / shows the last message
    GreetingConsumer.java     # KafkaConsumer: subscribe, poll() loop on a thread, wakeup() on close
  src/test/...GreetingConsumerTest      # no broker: MockConsumer + message formatting
  src/test/...GreetingConsumerKafkaTest # Testcontainers: produces one record, waits for the loop
Dockerfile                    # ARG MODULE=producer|consumer
compose.yaml                  # Kafka (apache/kafka, KRaft) + producer + consumer
k8s/                          # StatefulSet for Kafka, Deployments for producer and 3 consumers
```

## 1. Local: the tests are the first run

```bash
./gradlew test
```

Two kinds of test. The *unit* tests need nothing installed: `kafka-clients` ships a
`MockProducer` and a `MockConsumer`, so `GreetingProducerTest` checks that the record goes to
topic `greetings` with the right key and value, and `GreetingConsumerTest` checks the loop
remembers and formats what it receives. The *integration* tests (`...KafkaTest`) start a real
`apache/kafka` broker in Docker with Testcontainers, publish `Hello, World!` and read it back;
they are skipped automatically where Docker is absent and run in GitHub Actions.

To run the jars yourself you need a broker. The quickest is the one from `compose.yaml`:

```bash
docker compose up -d kafka
./gradlew jar
java -jar producer/build/libs/app.jar      # KAFKA_BOOTSTRAP_SERVERS defaults to localhost:9092
java -jar consumer/build/libs/app.jar      # second terminal
```

Watch the producer print `sent "Hello, World!" -> greetings[1]@0` and the consumer print
`Hello, World!   (partition=1 offset=0 key=...)`: same partition, same offset. That pair of
numbers is the message's address inside Kafka.

Start the consumer *first* and the producer later, or the other way round: it makes no
difference. Start the producer with no broker at all and it prints
`WARNING: could not publish ... (is Kafka running? will retry)` and keeps serving `/health`;
nothing crashes, because a missing broker is normal in a distributed system.

## 2. Compose: scale the consumers

```bash
docker compose up -d --build
docker compose logs -f consumer            # a greeting every 10 seconds
```

Now add consumers and publish something of your own:

```bash
docker compose up -d --scale consumer=3
docker compose logs -f consumer            # each container logs its OWN partition(s)
curl -X POST -d 'Hello, Boss!' localhost:8080
```

With three consumers in group `hello-consumers` and three partitions, Kafka assigns one
partition to each. Stop one (`docker compose ps` lists them; e.g. `docker kill 05-hello-world-in-java-messaging-consumer-3`)
and watch its partition move to a survivor: that is a *rebalance*. Nothing in our code handles
it; the consumer group protocol inside `kafka-clients` does.

Peek at the raw topic from inside the broker, from the very first record:

```bash
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic greetings --from-beginning
```

The messages are still there after the consumers read them. Kafka is a **log**, not a queue
that empties: consumers only remember *how far they got* (their offset).

## 3. Kubernetes

```bash
kind create cluster --name hello
kubectl apply -k k8s/
kubectl rollout status statefulset/kafka && kubectl rollout status deploy/consumer
kubectl logs -l app=consumer -f --prefix     # three pods, three partitions
kubectl port-forward svc/producer 8080:8080 &
curl -X POST -d 'Hello, Boss!' localhost:8080
```

Kafka runs as a **StatefulSet**: its pod has a stable name (`kafka-0`), a stable DNS entry
(`kafka-0.kafka`, thanks to the headless Service) and its own persistent disk
(`volumeClaimTemplates`). Those three guarantees are what stateful software needs and what a
plain Deployment does not give. The producer and consumers are stateless, so they are
ordinary Deployments; `kubectl scale deploy/consumer --replicas=1` and back shows the
rebalance again.

This single-node setup is for learning. Production clusters run several brokers and are
usually managed by an operator such as [Strimzi](https://strimzi.io), which turns topics, users and
brokers into Kubernetes resources.

Clean up: `kind delete cluster --name hello`.

## What to take away

* **Temporal decoupling.** The producer does not wait for, know of, or depend on the consumer.
  Start them in any order; stop the consumer, and the messages wait for it.
* **Partitions are the unit of parallelism.** Three partitions means up to three consumers in a
  group work in parallel. The key decides the partition, so records with the same key stay ordered.
* **A Kafka client is a loop.** `poll()`, handle, `poll()` again, on a thread of its own; `wakeup()`
  and `close()` on shutdown. Libraries wrap this in annotations, but this is what runs underneath.
* **Kafka keeps the data.** Consumers track offsets; the log stays. New consumers can replay it.
* **Stateful vs. stateless on Kubernetes.** StatefulSet + headless Service + PVC for the broker,
  Deployments for the apps.
