package com.coursewise;

import com.coursewise.auth.TrustedDeviceRepository;
import com.coursewise.auth.UserRepository;
import com.coursewise.auth.dto.LoginRequest;
import com.coursewise.auth.dto.LoginResponse;
import com.coursewise.auth.dto.RegisterRequest;
import com.coursewise.auth.dto.UserInfoResponse;
import com.coursewise.auth.dto.VerifyEmailRequest;
import com.coursewise.review.ReviewRepository;
import com.coursewise.review.dto.ReviewRequest;
import com.coursewise.review.dto.ReviewResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * End-to-end user journey across the auth and review features:
 * register -> verify email -> log in -> 2FA -> trust device -> log in again without 2FA -> submit a 
 * review -> log out.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("dev")
@TestPropertySource(properties = {"management.health.mail.enabled=false"})
class UserJourneyIntegrationTest {

    private static final String EMAIL = TestFixtures.uniqueEdinburghEmail();
    private static final String PASSWORD = "Password123";
    private static final String COURSE_CODE = "INFR10057";
    private static final ReviewRequest REVIEW = new ReviewRequest(4, 3, 5, 4, true, "Great course!");

    @LocalServerPort private int port;
    @Autowired private RestClient.Builder restClientBuilder;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private UserRepository userRepository;
    @Autowired private TrustedDeviceRepository trustedDeviceRepository;
    @Autowired private ReviewRepository reviewRepository;
    @MockitoBean private JavaMailSender mailSender;

    // Put in a BeforeEach in case more journey tests are added later
    @BeforeEach
    void resetDatabase() {
        jdbcTemplate.execute("TRUNCATE TABLE users, magic_links, trusted_devices, courses CASCADE");
        jdbcTemplate.update("INSERT INTO courses (code, title) VALUES (?, ?)", COURSE_CODE, "Software Testing");
    }

    @Test
    void newUser_canRegisterTrustDeviceSkip2faSubmitReviewAndLogOut() {
        // 1. Register
        ResponseEntity<Void> registration = client().post().uri("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new RegisterRequest(EMAIL, PASSWORD))
                .retrieve()
                .toBodilessEntity();

        assertThat(registration.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(userRepository.findByEmail(EMAIL).orElseThrow().isEmailVerified()).isFalse();
        assertThat(mailCount()).isEqualTo(1);
        String verificationToken = latestTokenSentTo(EMAIL);

        // 2. Verify email
        ResponseEntity<UserInfoResponse> verification = postToken("/api/v1/auth/verify-email", verificationToken);

        assertThat(verification.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(verification.getBody().email()).isEqualTo(EMAIL);
        assertThat(userRepository.findByEmail(EMAIL).orElseThrow().isEmailVerified()).isTrue();
        String verificationSession = TestFixtures.extractCookie(verification, "JSESSIONID");
        assertThat(getMe(verificationSession).getStatusCode()).isEqualTo(HttpStatus.OK); // quick sanity check that the session works

        // 3. Log in from a client with no cookies: the password alone is not enough
        ResponseEntity<LoginResponse> firstLogin = login(EMAIL, null);

        assertThat(firstLogin.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(firstLogin.getBody().status()).isEqualTo(LoginResponse.STATUS_2FA_REQUIRED);
        assertThat(firstLogin.getBody().user()).isNull();
        assertThat(TestFixtures.setCookies(firstLogin)).noneMatch(c -> c.startsWith("JSESSIONID="));
        assertThat(mailCount()).isEqualTo(2);
        String twoFactorToken = latestTokenSentTo(EMAIL);
        assertThat(twoFactorToken).isNotEqualTo(verificationToken);

        // 4. Complete 2FA with the emailed link: a session starts
        ResponseEntity<UserInfoResponse> twoFactor = postToken("/api/v1/auth/verify-2fa", twoFactorToken);

        assertThat(twoFactor.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(twoFactor.getBody().id()).isEqualTo(verification.getBody().id());
        String twoFactorSession = TestFixtures.extractCookie(twoFactor, "JSESSIONID");

        ResponseEntity<UserInfoResponse> meResponse = getMe(twoFactorSession);
        assertThat(meResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(meResponse.getBody().email()).isEqualTo(EMAIL);

        // 5. Trust this device: a trusted-device cookie is issued and recorded
        ResponseEntity<Void> trust = client().post().uri("/api/v1/auth/trust-device")
                .header(HttpHeaders.COOKIE, twoFactorSession)
                .header(HttpHeaders.USER_AGENT, "JourneyTestBrowser/1.0")
                .retrieve()
                .toBodilessEntity();

        assertThat(trust.getStatusCode()).isEqualTo(HttpStatus.OK);
        String trustedDeviceCookie = TestFixtures.extractCookie(trust, "coursewise_td");
        assertThat(trustedDeviceRepository.count()).isEqualTo(1);

        // 6. Log in again, as a new browser session holding only the trusted-device cookie: no 2FA
        ResponseEntity<LoginResponse> secondLogin = login(EMAIL, trustedDeviceCookie);

        assertThat(secondLogin.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(secondLogin.getBody().status()).isEqualTo(LoginResponse.STATUS_AUTHENTICATED);
        assertThat(secondLogin.getBody().user().id()).isEqualTo(verification.getBody().id());
        assertThat(mailCount()).as("no further 2FA email").isEqualTo(2);
        String trustedSession = TestFixtures.extractCookie(secondLogin, "JSESSIONID");
        assertThat(trustedSession).isNotEqualTo(twoFactorSession);

        // 7. Submit a review using the session from the 2FA-free login
        ResponseEntity<ReviewResponse> submission = client().post()
                .uri("/api/v1/courses/{code}/reviews", COURSE_CODE)
                .header(HttpHeaders.COOKIE, trustedSession)
                .contentType(MediaType.APPLICATION_JSON)
                .body(REVIEW)
                .retrieve()
                .toEntity(ReviewResponse.class);

        assertThat(submission.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(submission.getBody().reviewerId()).isEqualTo(verification.getBody().id());
        assertThat(reviewRepository.count()).isEqualTo(1);

        // 8. Log out: that session can no longer be used to read the profile or change data
        ResponseEntity<Void> logout = client().post().uri("/api/v1/auth/logout")
                .header(HttpHeaders.COOKIE, trustedSession + "; " + trustedDeviceCookie)
                .retrieve()
                .toBodilessEntity();

        assertThat(logout.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(TestFixtures.setCookies(logout))
                .anyMatch(c -> c.startsWith("JSESSIONID=") && c.contains("Max-Age=0"));
        assertThatThrownBy(() -> getMe(trustedSession))
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
        assertThatThrownBy(() -> client().delete()
                .uri("/api/v1/courses/{code}/reviews", COURSE_CODE)
                .header(HttpHeaders.COOKIE, trustedSession)
                .retrieve()
                .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);

        // The review outlives the session and is publicly visible
        List<ReviewResponse> publicReviews = client().get()
                .uri("/api/v1/courses/{code}/reviews", COURSE_CODE)
                .retrieve()
                .body(new ParameterizedTypeReference<List<ReviewResponse>>() {});

        assertThat(publicReviews).singleElement().satisfies(r -> {
            assertThat(r.reviewerId()).isEqualTo(verification.getBody().id());
            assertThat(r.body()).isEqualTo("Great course!");
        });
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private RestClient client() {
        return restClientBuilder.baseUrl("http://localhost:" + port).build();
    }

    private ResponseEntity<UserInfoResponse> postToken(String path, String token) {
        return client().post().uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new VerifyEmailRequest(token))
                .retrieve()
                .toEntity(UserInfoResponse.class);
    }

    /** Logs in with the test password, sending the given cookie if it is not null. */
    private ResponseEntity<LoginResponse> login(String email, String cookie) {
        return client().post().uri("/api/v1/auth/login")
                .headers(headers -> {
                    if (cookie != null) {
                        headers.add(HttpHeaders.COOKIE, cookie);
                    }
                })
                .contentType(MediaType.APPLICATION_JSON)
                .body(new LoginRequest(email, PASSWORD))
                .retrieve()
                .toEntity(LoginResponse.class);
    }

    private ResponseEntity<UserInfoResponse> getMe(String session) {
        return client().get().uri("/api/v1/auth/me")
                .header(HttpHeaders.COOKIE, session)
                .retrieve()
                .toEntity(UserInfoResponse.class);
    }

    private int mailCount() {
        return Mockito.mockingDetails(mailSender).getInvocations().size();
    }

    private String latestTokenSentTo(String email) {
        SimpleMailMessage message = Mockito.mockingDetails(mailSender).getInvocations().stream()
                .map(invocation -> (SimpleMailMessage) invocation.getArgument(0))
                .filter(m -> Arrays.asList(m.getTo()).contains(email))
                .reduce((first, second) -> second)
                .orElseThrow();

        Matcher matcher = Pattern.compile("token=(\\S+)").matcher(message.getText());
        if (!matcher.find()) {
            throw new IllegalStateException("No token found in email body");
        }
        return matcher.group(1);
    }
}
