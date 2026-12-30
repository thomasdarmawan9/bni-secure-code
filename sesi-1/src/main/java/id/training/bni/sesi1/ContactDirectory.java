package id.training.bni.sesi1;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ContactDirectory {
    private final JdbcClient jdbc;

    ContactDirectory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Contact> findByName(String name) {
        return jdbc.sql("SELECT display_name, department FROM contacts WHERE display_name = :name")
            .param("name", name)
            .query(Contact.class)
            .list();
    }

    record Contact(String displayName, String department) {}
}
