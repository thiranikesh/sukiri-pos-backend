package lk.acpt.pos.sukiri_pos.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import lk.acpt.pos.sukiri_pos.entity.User;
import lk.acpt.pos.sukiri_pos.entity.enums.Role;
import lk.acpt.pos.sukiri_pos.repository.UserRepository;

/**
 * Base class for API integration tests: full Spring context, in-memory H2, MockMvc,
 * and helpers to log in as an admin or a cashier.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestSupport {

    protected static final String PASSWORD = "secret123";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    protected String adminToken() throws Exception {
        return tokenFor("test_admin", Role.ADMIN);
    }

    protected String cashierToken() throws Exception {
        return tokenFor("test_cashier", Role.CASHIER);
    }

    protected String bearer(String token) {
        return "Bearer " + token;
    }

    /** Creates the user on first use, then logs in through the real endpoint. */
    protected String tokenFor(String username, Role role) throws Exception {
        if (!userRepository.existsByUsername(username)) {
            User u = new User();
            u.setUsername(username);
            u.setFullName("Test " + role.name().toLowerCase());
            u.setRole(role);
            u.setPasswordHash(passwordEncoder.encode(PASSWORD));
            u.setActive(true);
            userRepository.save(u);
        }
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    protected <T> T read(String json, String path) {
        return JsonPath.read(json, path);
    }
}
