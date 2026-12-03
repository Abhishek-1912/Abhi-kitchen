package com.abhikitchen;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** One PostgreSQL container shared by all integration tests. All keys and passwords here are test-only values. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.password=unused",
        "app.delivery-otp.key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "app.auth.jwt-secret=AQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "app.auth.otp-hash-key=AgAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "app.admin.name=Test Admin",
        "app.admin.phone=9000000001",
        "app.admin.email=admin@example.test",
        "app.admin.password=test-only-password",
        "app.rate-limit.auth-per-minute=100000",
        "app.uploads.dir=target/test-uploads"
})
@AutoConfigureMockMvc
@Import(RecordingOtpSenders.class)
public abstract class PostgresTest {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    static {
        POSTGRES.start();
    }
}
