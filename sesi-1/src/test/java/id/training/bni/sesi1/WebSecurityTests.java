package id.training.bni.sesi1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
    "S1_MEMBER_PASSWORD=fixture-member-only",
    "S1_ADMIN_PASSWORD=fixture-admin-only"
})
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class WebSecurityTests {
    @Autowired
    MockMvc mvc;

    @Test
    void parameterizedLookupAcceptsNamesWithApostrophes() throws Exception {
        mvc.perform(get("/contacts").param("name", "D'Angelo").with(user("member").roles("MEMBER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].displayName").value("D'Angelo"));
    }

    @Test
    void thymeleafRendersUserMarkupAsText() throws Exception {
        mvc.perform(get("/notes").param("text", "<em>catatan</em>").with(user("member").roles("MEMBER")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("&lt;em&gt;catatan&lt;/em&gt;")))
            .andExpect(content().string(not(containsString("<em>catatan</em>"))))
            .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")));
    }

    @Test
    void changingSessionDataRequiresCsrfAndDoesNotLogTheNote(CapturedOutput output) throws Exception {
        var session = new MockHttpSession();
        var member = user("member").roles("MEMBER");
        String note = "catatan-pribadi-fixture";

        mvc.perform(post("/profile/note").session(session).with(member)
                .contentType("application/x-www-form-urlencoded").param("text", note))
            .andExpect(status().isForbidden());
        assertThat(session.getAttribute("note")).isNull();

        mvc.perform(post("/profile/note").session(session).with(member).with(csrf())
                .contentType("application/x-www-form-urlencoded").param("text", note))
            .andExpect(redirectedUrl("/profile/note"));
        assertThat(session.getAttribute("note")).isEqualTo(note);
        assertThat(output.getAll()).contains("event=profile_note_updated actor=member").doesNotContain(note);
    }

    @Test
    void loginRotatesSessionIdAndLogoutInvalidatesSession(CapturedOutput output) throws Exception {
        var previous = new MockHttpSession();
        String previousId = previous.getId();
        String fixture = "fixture-member-only";

        var loggedIn = mvc.perform(post("/login").session(previous).with(csrf())
                .param("username", "member").param("password", fixture))
            .andExpect(redirectedUrl("/"))
            .andReturn();
        HttpSession authenticated = loggedIn.getRequest().getSession(false);
        assertThat(authenticated).isInstanceOf(MockHttpSession.class);
        assertThat(authenticated.getId()).isNotEqualTo(previousId);

        mvc.perform(get("/").session((MockHttpSession) authenticated)).andExpect(status().isOk());
        mvc.perform(post("/logout").session((MockHttpSession) authenticated).with(csrf()))
            .andExpect(redirectedUrl("/login?logout"));
        assertThat(((MockHttpSession) authenticated).isInvalid()).isTrue();
        assertThat(output.getAll()).contains("event=login_succeeded actor=member").doesNotContain(fixture);
    }

    @Test
    void failedLoginLogsAnEventWithoutLoggingSubmittedValues(CapturedOutput output) throws Exception {
        mvc.perform(post("/login").with(csrf()).param("username", "fixture-unknown-user")
                .param("password", "fixture-incorrect"))
            .andExpect(redirectedUrl("/login?error"));
        assertThat(output.getAll()).contains("event=login_failed")
            .doesNotContain("fixture-unknown-user", "fixture-incorrect");
    }

    @Test
    void adminRouteRequiresAdminRole() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin").with(user("member").roles("MEMBER"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void xmlAcceptsPlainDocumentsAndRejectsDoctype() throws Exception {
        var member = user("member").roles("MEMBER");
        mvc.perform(post("/xml").contentType("application/xml").content("<note>halo</note>")
                .with(member).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.root").value("note"));

        mvc.perform(post("/xml").contentType("application/xml").content("<!DOCTYPE note><note/>")
                .with(member).with(csrf()))
            .andExpect(status().isBadRequest());
    }

    @Test
    void xmlRejectsOversizedBodies() throws Exception {
        mvc.perform(post("/xml").contentType("application/xml").content("<note>" + "x".repeat(8192) + "</note>")
                .with(user("member").roles("MEMBER")).with(csrf()))
            .andExpect(status().isPayloadTooLarge());
    }
}
