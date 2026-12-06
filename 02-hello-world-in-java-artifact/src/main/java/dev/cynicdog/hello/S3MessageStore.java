package dev.cynicdog.hello;

import software.amazon.awssdk.services.s3.S3Client;

/** HELLO_STORE=s3: the message is an object (bucket + key) in an S3-compatible store. */
public record S3MessageStore(S3Client s3, String bucket, String key) implements MessageStore {

    @Override
    public String read() {
        return s3.getObjectAsBytes(b -> b.bucket(bucket).key(key)).asUtf8String().strip();
    }

    @Override
    public String location() {
        return "object s3://" + bucket + "/" + key + " at "
                + s3.serviceClientConfiguration().endpointOverride().map(Object::toString).orElse("AWS");
    }
}
