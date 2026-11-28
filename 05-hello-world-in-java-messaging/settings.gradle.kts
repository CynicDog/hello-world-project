rootProject.name = "hello-world-messaging"

// Two independent applications, one build. They never import each other:
// the only thing they share is the name of a Kafka topic.
include("producer", "consumer")
