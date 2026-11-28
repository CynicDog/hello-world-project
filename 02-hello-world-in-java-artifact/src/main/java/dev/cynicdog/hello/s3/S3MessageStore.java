package dev.cynicdog.hello.s3;

import dev.cynicdog.hello.MessageStore;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

/**
 * Profile "s3": the message is an object (bucket + key) in an S3-compatible store.
 */
@Component
@Profile("s3")
public class S3MessageStore implements MessageStore {

    private final S3Client s3;
    private final S3Properties properties;

    public S3MessageStore(S3Client s3, S3Properties properties) {
        this.s3 = s3;
        this.properties = properties;
    }

    @Override
    public String read() {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(properties.bucket())
                .key(properties.key())
                .build();
        return s3.getObjectAsBytes(request).asUtf8String().strip();
    }

    @Override
    public String location() {
        return "object s3://" + properties.bucket() + "/" + properties.key()
                + " at " + properties.endpoint();
    }
}
