package com.aws.sgmanager.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.auth.credentials.*;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.core.retry.backoff.BackoffStrategy;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.ec2.Ec2Client;

import java.time.Duration;

/**
 * AWS SDK 설정
 * - 운영 환경(prod): IAM Role 사용 (EC2 Instance Profile 또는 ECS Task Role)
 * - 개발 환경(dev, local): 환경변수 또는 프로파일 기반 자격증명
 */
@Slf4j
@Configuration
public class AwsConfig {

    @Value("${aws.region:us-east-1}")
    private String region;

    @Value("${aws.auth.use-instance-profile:false}")
    private boolean useInstanceProfile;

    @Value("${aws.auth.profile-name:default}")
    private String profileName;

    @Value("${aws.accessKeyId:}")
    private String accessKeyId;

    @Value("${aws.secretAccessKey:}")
    private String secretAccessKey;

    /**
     * 운영 환경용 EC2 클라이언트 (IAM Role 사용)
     */
    @Bean
    @Profile("prod")
    public Ec2Client ec2ClientProd() {
        log.info("Initializing EC2 Client for PRODUCTION environment using IAM Instance Profile");

        AwsCredentialsProvider credentialsProvider = InstanceProfileCredentialsProvider.builder()
                .asyncCredentialUpdateEnabled(true)
                .build();

        return createEc2Client(credentialsProvider);
    }

    /**
     * 개발 환경용 EC2 클라이언트 (프로파일 또는 환경변수 사용)
     */
    @Bean
    @Profile({"dev", "local"})
    public Ec2Client ec2ClientDev() {
        log.info("Initializing EC2 Client for DEVELOPMENT environment");

        AwsCredentialsProvider credentialsProvider = createDevelopmentCredentialsProvider();

        return createEc2Client(credentialsProvider);
    }

    /**
     * 개발 환경용 자격증명 제공자 생성
     * 우선순위:
     * 1. 환경변수 (AWS_ACCESS_KEY_ID, AWS_SECRET_ACCESS_KEY)
     * 2. AWS 프로파일 (~/.aws/credentials)
     * 3. 설정 파일 값
     */
    private AwsCredentialsProvider createDevelopmentCredentialsProvider() {
        // 1순위: 명시적으로 설정된 자격증명
        if (accessKeyId != null && !accessKeyId.isEmpty() &&
            secretAccessKey != null && !secretAccessKey.isEmpty()) {
            log.info("Using explicit credentials from configuration");
            return StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKeyId, secretAccessKey)
            );
        }

        // 2순위: AWS 프로파일
        if (profileName != null && !profileName.isEmpty() && !"default".equals(profileName)) {
            log.info("Using AWS profile: {}", profileName);
            return ProfileCredentialsProvider.builder()
                    .profileName(profileName)
                    .build();
        }

        // 3순위: 기본 자격증명 체인 (환경변수 -> 프로파일 -> EC2 Instance Profile)
        log.info("Using default AWS credentials chain");
        return DefaultCredentialsProvider.builder()
                .asyncCredentialUpdateEnabled(true)
                .build();
    }

    /**
     * EC2 클라이언트 생성 (공통)
     * - Exponential Backoff 재시도 정책
     * - 타임아웃 설정
     */
    private Ec2Client createEc2Client(AwsCredentialsProvider credentialsProvider) {
        ClientOverrideConfiguration clientConfig = ClientOverrideConfiguration.builder()
                .apiCallTimeout(Duration.ofSeconds(30))
                .apiCallAttemptTimeout(Duration.ofSeconds(10))
                .retryPolicy(RetryPolicy.builder()
                        .numRetries(3)
                        .backoffStrategy(BackoffStrategy.defaultStrategy())
                        .throttlingBackoffStrategy(BackoffStrategy.defaultThrottlingStrategy())
                        .build())
                .build();

        Ec2Client client = Ec2Client.builder()
                .region(Region.of(region))
                .credentialsProvider(credentialsProvider)
                .overrideConfiguration(clientConfig)
                .build();

        log.info("EC2 Client initialized successfully - Region: {}", region);

        // 연결 테스트
        try {
            client.describeRegions(r -> r.maxResults(1));
            log.info("AWS EC2 connection test successful");
        } catch (Exception e) {
            log.error("AWS EC2 connection test failed", e);
            throw new IllegalStateException("Failed to connect to AWS EC2", e);
        }

        return client;
    }

    /**
     * 테스트 환경용 Mock EC2 클라이언트
     */
    @Bean
    @Profile("test")
    public Ec2Client ec2ClientTest() {
        log.info("Initializing MOCK EC2 Client for TEST environment");
        // 테스트에서는 Mock 객체를 사용하므로 실제 클라이언트는 생성하지 않음
        return null;
    }
}
