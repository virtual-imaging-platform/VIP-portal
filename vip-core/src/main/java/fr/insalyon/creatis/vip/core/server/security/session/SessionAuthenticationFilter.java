package fr.insalyon.creatis.vip.core.server.security.session;

import fr.insalyon.creatis.vip.core.client.view.CoreConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

public class SessionAuthenticationFilter extends OncePerRequestFilter {

    private final Logger logger = LoggerFactory.getLogger(getClass());

    private final AuthenticationProvider authenticationProvider;
    private final AuthenticationEntryPoint authenticationEntryPoint;

    public SessionAuthenticationFilter(AuthenticationProvider authenticationProvider,
            AuthenticationEntryPoint authenticationEntryPoint) {
        this.authenticationProvider = authenticationProvider;
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        Cookie[] cookies = request.getCookies();

        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (CoreConstants.COOKIES_SESSION.equals(cookie.getName())) {
                    try {
                        logger.debug("Cookie session found!");

                        SessionAuthenticationToken token = new SessionAuthenticationToken(null, cookie.getValue(), null,
                                false);
                        Authentication result = authenticationProvider.authenticate(token);

                        logger.debug("Session authentication success for: {}", result);

                        // set the authentication in spring context
                        SecurityContextHolder.getContext().setAuthentication(result);
                    } catch (AuthenticationException e) {
                        SecurityContextHolder.clearContext();
                        logger.debug("Session authentication failed for session: {}", cookie.getValue(), e);
                        // this must not stop the chain as a user with a wrong cookie must still be able to create a
                        // new one. So let's ignore and go on
                    } catch (Exception e) {
                        SecurityContextHolder.clearContext();

                        // if there is a runtime exception, we catch it to have a nice json error
                        logger.error("Unexpected error while authenticating ", e);
                        authenticationEntryPoint.commence(request, response,
                                new AuthenticationServiceException("Internal Authentication Error"));
                        // must return, because authenticationEntryPoint generates a response, and nothing must be
                        // written afterwards
                        return;
                    }
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
