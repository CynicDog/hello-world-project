# 02 · Hello, World! in Java — artifact

In project 01 the message was a *configuration value*. Here it becomes an *artifact*: a piece of
data that lives somewhere outside the process, in three different kinds of storage. The
application does not change between them; it only asks a `MessageStore` for the message.

```
                               ┌─ HELLO_STORE=h2   ─▶ JdbcMessageStore ─▶ row in table GREETING (H2, in-memory)
Hello.main ─▶ MessageStores.create ─┼─ HELLO_STORE=file ─▶ FileMessageStore ─▶ ./message.txt on disk
                               └─ HELLO_STORE=s3   ─▶ S3MessageStore   ─▶ s3://hello/message.txt (RustFS/MinIO/AWS)
```

One environment variable, `HELLO_STORE`, decides which implementation `MessageStores.create`
builds. It is a plain `switch`; there is no framework doing the wiring.

## What's in the box

```
src/main/java/dev/cynicdog/hello/
  Hello.java                   # main(): build the store, print the message, serve it
  Config.java                  # same YAML + ${VAR:default} loader as project 01
  MessageStore.java            # the interface: read() + location()
  MessageStores.java           # switch (HELLO_STORE) { h2 -> ..., file -> ..., s3 -> ... }
  JdbcMessageStore.java        # plain JDBC: runs schema.sql + data.sql, SELECT message FROM greeting
  FileMessageStore.java        # Files.readString(path)
  S3MessageStore.java          # GetObject bucket/key with the AWS SDK v2
  HelloServer.java             # JDK HttpServer: GET / (message) and GET /where (which store)
src/main/resources/
  application.yaml             # hello.store, hello.h2.*, hello.file.*, hello.s3.* (all overridable by env)
  schema.sql, data.sql         # CREATE TABLE greeting / INSERT 'Hello, World!'
message.txt                    # the file read by the file store and uploaded to the bucket
compose.yaml                   # three apps + object store + a one-shot upload job
```

## 1. H2 in-memory database

```bash
./gradlew test                      # Jdbc, File and MessageStores tests; the S3 test needs Docker
./gradlew jar
java -jar build/libs/app.jar        # HELLO_STORE defaults to h2
curl localhost:8080 ; curl localhost:8080/where
```

On startup `JdbcMessageStore` runs `schema.sql` and `data.sql` through JDBC against an H2
database that lives inside the JVM. The message is now a **row**: `SELECT message FROM greeting WHERE id = 1`.
Stop the process and the row is gone, which is exactly what "in-memory" means. (Project 04
makes it durable with PostgreSQL.)

## 2. A file on the local file system

```bash
HELLO_STORE=file java -jar build/libs/app.jar
```

Reads `./message.txt`. Edit the file, `curl localhost:8080` again: the new text appears without a
restart, because the store reads the file on every request. Point it elsewhere with
`HELLO_FILE=/some/path.txt`.

## 3. An object in an S3-compatible bucket (Compose)

```bash
docker compose up --build -d
docker compose logs hello-h2 hello-file hello-s3 | grep "Hello, World"
curl localhost:8083/where
```

`compose.yaml` starts an object store ([RustFS](https://github.com/rustfs/rustfs), which speaks the
same S3 API as MinIO and AWS S3), waits until it is healthy, then runs a one-shot
`objectstore-init` job that creates bucket `hello` and uploads `message.txt` with the AWS CLI.
Only then does `hello-s3` start and read `s3://hello/message.txt`.

Browse the bucket at <http://localhost:9001> (user `rustfsadmin`, password `rustfsadmin`).
Replace the object and curl again:

```bash
echo "Hello, Boss!" > /tmp/m.txt
docker compose run --rm -v /tmp/m.txt:/m.txt objectstore-init \
  'aws --endpoint-url http://objectstore:9000 s3 cp /m.txt s3://hello/message.txt'
curl localhost:8083
```

> MinIO archived its open-source repository in April 2026 and its Docker Hub images are no
> longer published, so this project uses RustFS as the drop-in. Nothing in the Java code is
> store-specific: set `S3_ENDPOINT`, `AWS_ACCESS_KEY_ID` and `AWS_SECRET_ACCESS_KEY` to a MinIO
> server or to AWS and it works unchanged.

The S3 test (`S3MessageStoreTest`) starts a throw-away RustFS container with
**Testcontainers**, uploads the message and asserts the app reads it back. It runs in GitHub
Actions (which has Docker) and is skipped automatically on machines without Docker.

## What to take away

* **Program to an interface.** `MessageStore` has three implementations; the server and the
  tests do not know which one is active.
* **One variable selects the wiring, others select values.** `HELLO_STORE` chooses the store,
  `HELLO_FILE`, `S3_ENDPOINT`, ... tell it where to look. A `switch` statement is all the
  "dependency injection" this needs.
* **Seeding is a separate job.** The bucket is filled by `objectstore-init`, not by the app.
  Data lifecycle and application lifecycle are different things.
* **Object storage is the cloud's file system.** Same code for a laptop store and for AWS S3.
