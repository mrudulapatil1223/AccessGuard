package dev.accessguard;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
class SecurityConfiguration {
    @Bean
    PasswordEncoder encoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService users(IdentityStore store) {
        return username -> {
            var identity = store.identity(username);
            if (identity == null) throw new UsernameNotFoundException("Unknown account");
            return User.withUsername(username).password(identity.hash()).disabled(!identity.account().enabled())
                    .authorities(List.of()).build();
        };
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, IdentityStore store) throws Exception {
        var api = PathPatternRequestMatcher.withDefaults().matcher("/api/**");
        http.authorizeHttpRequests(rules -> rules.requestMatchers("/login", "/style.css", "/portal.js",
                        "/health", "/error").permitAll().anyRequest().authenticated())
                .exceptionHandling(errors -> errors.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), api)
                        .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/login"),
                                AnyRequestMatcher.INSTANCE))
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true)
                        .successHandler((request, response, auth) -> {
                            var identity = store.identity(auth.getName());
                            if (identity == null || !identity.account().enabled()) {
                                request.getSession().invalidate();
                                throw new BadCredentialsException("Account unavailable");
                            }
                            request.getSession().setAttribute("revision", identity.revision());
                            response.sendRedirect("/");
                        }).permitAll())
                .logout(logout -> logout.deleteCookies("JSESSIONID").logoutSuccessUrl("/login?logout"))
                .addFilterBefore(new RevisionFilter(store), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
