package id.training.bni.sesi1;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

@Component
class SecurityAudit {
    private static final Logger LOG = LoggerFactory.getLogger(SecurityAudit.class);

    @EventListener
    public void loginSucceeded(AuthenticationSuccessEvent event) {
        LOG.info("event=login_succeeded actor={}", event.getAuthentication().getName());
    }

    @EventListener
    public void loginFailed(AbstractAuthenticationFailureEvent event) {
        LOG.warn("event=login_failed");
    }
}
