package id.training.bni.sesi1;

import java.io.IOException;
import java.security.Principal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

@Controller
class LabController {
    private static final Logger LOG = LoggerFactory.getLogger(LabController.class);
    private static final int MAX_XML_BYTES = 8192;
    private final ContactDirectory contacts;
    private final SafeXml xml;

    LabController(ContactDirectory contacts, SafeXml xml) {
        this.contacts = contacts;
        this.xml = xml;
    }

    @GetMapping("/")
    String index() {
        return "index";
    }

    @GetMapping(path = "/contacts", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    Object findContacts(@RequestParam String name) {
        if (name.isBlank() || name.length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nama tidak valid.");
        }
        return contacts.findByName(name);
    }

    @GetMapping("/notes")
    String notes(@RequestParam(defaultValue = "") String text, Model model) {
        model.addAttribute("note", checkedNote(text));
        return "note";
    }

    @PostMapping(path = "/profile/note", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    String saveNote(@RequestParam String text, HttpSession session, Principal actor) {
        session.setAttribute("note", checkedNote(text));
        LOG.info("event=profile_note_updated actor={}", actor.getName());
        return "redirect:/profile/note";
    }

    @GetMapping("/profile/note")
    String profileNote(HttpSession session, Model model) {
        model.addAttribute("note", session.getAttribute("note"));
        return "note";
    }

    @PostMapping(path = "/xml", consumes = MediaType.APPLICATION_XML_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    XmlResult inspectXml(HttpServletRequest request) throws IOException {
        byte[] body = request.getInputStream().readNBytes(MAX_XML_BYTES + 1);
        if (body.length > MAX_XML_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        }
        return new XmlResult(xml.rootName(body));
    }

    @GetMapping(path = "/admin", produces = MediaType.TEXT_PLAIN_VALUE)
    @ResponseBody
    String admin() {
        return "Area administrator";
    }

    private String checkedNote(String text) {
        if (text.length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Catatan terlalu panjang.");
        }
        return text;
    }

    record XmlResult(String root) {}
}
