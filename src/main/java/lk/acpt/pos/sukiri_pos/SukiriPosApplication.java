package lk.acpt.pos.sukiri_pos;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SukiriPosApplication {

	public static final String TIME_ZONE = "Asia/Colombo";

	static {
		// Runs on class load, so it also applies when deployed as a WAR through ServletInitializer.
		TimeZone.setDefault(TimeZone.getTimeZone(TIME_ZONE));
	}

	public static void main(String[] args) {
		SpringApplication.run(SukiriPosApplication.class, args);
	}

}
