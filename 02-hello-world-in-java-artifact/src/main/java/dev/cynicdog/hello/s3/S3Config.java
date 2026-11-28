package dev.cynicdog.hello.s3;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * One S3 client, pointed at whatever endpoint the configuration names.
 * The same code talks to RustFS or MinIO on your laptop and to AWS S3 in production;
 * only the endpoint and the credentials change.
 */
@Configuration
@Profile("s3")
public class S3Config {

    @Bean
    S3Client s3Client(S3Properties p) {
        return S3Client.builder()
                .endpointOverride(p.endpoint())
                .region(Region.of(p.region()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(p.accessKey(), p.secretKey())))
                // http://host:9000/bucket/key instead of http://bucket.host:9000/key,
                // which local object stores expect.
                .forcePathStyle(true)
                .build();
    }
}
