package lk.acpt.pos.sukiri_pos.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Jwt jwt = new Jwt();
    private final Cors cors = new Cors();
    private final Seed seed = new Seed();

    @Getter
    @Setter
    public static class Jwt {
        /** Base64-encoded HMAC secret, at least 256 bits. */
        private String secret;
        private long expirationMs = 43_200_000L;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));
    }

    @Getter
    @Setter
    public static class Seed {
        private boolean sampleData = true;
    }
}
