package coms309.auth.session;

import coms309.people.Person;
import lombok.Getter;

import java.util.*;

@Getter
public class Session {
    private static final HashMap<String, Session> _sessions = new HashMap<>();

    public static Set<Map.Entry<String, Session>> getSessions() {
        return _sessions.entrySet();
    }

    public static Session end(String id) {
        return _sessions.remove(id);
    }

    public static Session get(String id) {
        return _sessions.get(id);
    }

    private final Person user;
    public final String id;

    public String getUsername() {
        return user.getFirstName();
    }

    public Session(Person person) {
        id = UUID.randomUUID().toString();
        this.user = person;
        _sessions.put(id, this);
    }
}
