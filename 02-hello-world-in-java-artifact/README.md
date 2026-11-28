# 02 · Hello, World! in Java — artifact

In project 01 the message was a *configuration value*. Here it becomes an *artifact*: a piece of
data that lives somewhere outside the process, in three different kinds of storage. The
application does not change between them; it only asks a `MessageStore` for the message.

```
                      ┌─ profile h2   ─▶ JdbcMessageStore ─▶ row in table GREETING (H2, in-memory)
HelloController ─▶ MessageStore ─┼─ profile file ─▶ FileMessageStore ─▶ ./message.txt on disk
                      └─ profile s3   ─▶ S3MessageStore   ─▶ s3://hello/message.txt (RustFS/MinIO/AWS)
```

The *Spring profile* (`SPRING_PROFILES_ACTIVE`) decides which implementation is wired in.

## What's in the box

```
src/main/java/dev/cynicdog/hello/
  MessageStore.java            # the interface: read() + location()
  jdbc/JdbcMessageStore.java   # @Profile("h2")   SELECT message FROM greeting
  file/FileMessageStore.java   # @Profile("file") Files.readString(path)
  s3/S3MessageStore.java       # @Profile("s3")   GetObject bucket/key  (AWS SDK v2)
  s3/S3Config.java             # builds the S3Client from hello.s3.* properties
src/main/resources/
  application.yaml             # common settings
  application-h2.yaml          # datasource + schema.sql/data.sql seeding
  application-file.yaml        # hello.file.path = ${HELLO_FILE:./message.txt}
  application-s3.yaml          # endpoint, credentials, bucket, key (all overridable by env)
  schema.sql, data.sql         # CREATE TABLE greeting / INSERT 'Hello, World!'
message.txt                    # the file used by the file profile and uploaded to the bucket
compose.yaml                   # three apps + object store + a one-shot upload job
```

## 1. H2 in-memory database

```bash
./gradlew test                      # JdbcMessageStoreTests + FileMessageStoreTests (S3 test needs Docker)
./gradlew bootJar
SPRING_PROFILES_ACTIVE=h2 java -jar build/libs/app.jar
curl localhost:8080 ; curl localhost:8080/where
```

On startup Spring Boot runs `schema.sql` and `data.sql` against an H2 database that lives
inside the JVM. The message is now a **row**: `SELECT message FROM greeting WHERE id = 1`.
Stop the process and the row is gone, which is exactly what "in-memory" means. (Project 04
makes it durable with PostgreSQL.)

## 2. A file on the local file system

```bash
SPRING_PROFILES_ACTIVE=file java -jar build/libs/app.jar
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

The S3 test (`S3MessageStoreTests`) starts a throw-away RustFS container with
**Testcontainers**, uploads the message and asserts the app reads it back. It runs in GitHub
Actions (which has Docker) and is skipped automatically on machines without Docker.

## What to take away

* **Program to an interface.** `MessageStore` has three implementations; the controller and the
  tests do not know which one is active.
* **Profiles select wiring, environment variables select values.** `SPRING_PROFILES_ACTIVE`
  chooses the store, `HELLO_FILE`, `S3_ENDPOINT`, ... tell it where to look.
* **Seeding is a separate job.** The bucket is filled by `objectstore-init`, not by the app.
  Data lifecycle and application lifecycle are different things.
* **Object storage is the cloud's file system.** Same code for a laptop store and for AWS S3.
