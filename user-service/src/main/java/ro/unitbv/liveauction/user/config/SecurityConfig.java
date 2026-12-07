package ro.unitbv.liveauction.user.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * user-service does NOT authenticate HTTP requests itself: the api-gateway validates the JWT and forwards
 * {@code X-User-Name}. Spring Security is used here for the login on the standard {@code users} and
 * {@code authorities} tables (course 4, slide 17), for BCrypt and for the JWT encoder.
 * <p>
 * TODO(D) S3, see docs/team/D.md and ADR-005:
 * <ul>
 *   <li>a {@code JdbcUserDetailsManager} bean over the DataSource (default queries of the standard schema) and an
 *       {@code AuthenticationManager} with a {@code DaoAuthenticationProvider} that uses it and the BCrypt encoder;</li>
 *   <li>a {@code JwtEncoder} bean (Nimbus, HS256, secret {@code app.jwt.secret}): {@code sub} = username,
 *       {@code roles} = the authorities;</li>
 *   <li>protect {@code /internal/**} with a filter that checks {@code X-Internal-Key} against
 *       {@code app.internal-api-key} (401 ProblemDetail otherwise).</li>
 * </ul>
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
