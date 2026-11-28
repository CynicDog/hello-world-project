package dev.cynicdog.hello;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

/** store = s3: the message is an object (bucket + key) in an S3-compatible store. */
public final class S3MessageStore implements MessageStore {

    private final S3Client s3;
    private final String bucket;
    private final String key;

    public S3MessageStore(S3Client s3, String bucket, String key) {
        this.s3 = s3;
        this.bucket = bucket;
        this.key = key;
    }

    @Override
    public String read() {
        GetObjectRequest request = GetObjectRequest.builder().bucket(bucket).key(key).build();
        return s3.getObjectAsBytes(request).asUtf8String().strip();
    }

    @Override
    public String location() {
        return "object s3://" + bucket + "/" + key + " at " + s3.serviceClientConfiguration().endpointOverride().map(Object::toString).orElse("AWS");
    }
}
