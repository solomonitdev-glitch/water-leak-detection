package ke.solomon.waterleak.security;

import static ke.solomon.waterleak.api.Values.*;

import java.time.Instant;
import java.util.*;
import ke.solomon.waterleak.api.ApiException;
import ke.solomon.waterleak.storage.Db;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Accounts implements ApplicationRunner {
  private final Db db;
  private final Environment env;
  private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(12);

  public Accounts(Db db, Environment env) {
    this.db = db;
    this.env = env;
  }

  public Map<String, Object> user(long id) {
    return publicUser(db.one("SELECT * FROM users WHERE id=?", id));
  }

  public Map<String, Object> enabled(String username) {
    return db.optional("SELECT * FROM users WHERE username=? AND enabled=TRUE", username);
  }

  public Map<String, Object> publicUser(Map<String, Object> r) {
    return map(
        "id",
        Db.sid(r, "id"),
        "username",
        r.get("username"),
        "role",
        r.get("role"),
        "enabled",
        bool(r, "enabled"));
  }

  public Map<String, Object> login(String username, String password) {
    var user = enabled(username);
    // Always perform one BCrypt comparison to reduce username timing disclosure.
    String hash =
        user == null
            ? "$2a$12$AYhE3Zj6X9nBSCRW0VmR6ONPzfwcgYzj3vCXhDsGdq9Gllsp4URSC"
            : text(user, "password_hash");
    if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
        || !passwords.matches(password, hash)
        || user == null) throw new ApiException(401, "Invalid credentials");
    return publicUser(user);
  }

  @Transactional
  public Map<String, Object> create(Map<String, Object> body, Long actor) {
    String password = text(body, "password");
    if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
      throw new ApiException(400, "Password must fit BCrypt's 72-byte limit");
    long id =
        db.insert(
            "users",
            map(
                "username",
                text(body, "username"),
                "password_hash",
                passwords.encode(password),
                "role",
                text(body, "role"),
                "enabled",
                true,
                "created_at",
                Instant.now()));
    db.audit(actor, "USER_CREATED", "USER", Long.toString(id));
    return user(id);
  }

  @Transactional
  public Map<String, Object> change(long id, Map<String, Object> b, long actor) {
    // Serialise administrative changes; never disable/demote the final enabled administrator.
    db.one("SELECT * FROM pipeline_sections WHERE id=1 FOR UPDATE");
    var old = db.one("SELECT * FROM users WHERE id=? FOR UPDATE", id);
    if ("ADMIN".equals(old.get("role"))
        && bool(old, "enabled")
        && (!bool(b, "enabled") || !"ADMIN".equals(b.get("role")))
        && db.count("SELECT COUNT(*) FROM users WHERE role='ADMIN' AND enabled=TRUE") <= 1)
      throw new ApiException(409, "At least one enabled administrator is required");
    db.update("UPDATE users SET role=?,enabled=? WHERE id=?", b.get("role"), b.get("enabled"), id);
    db.audit(actor, "USER_UPDATED", "USER", Long.toString(id));
    return user(id);
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    db.one("SELECT * FROM pipeline_sections WHERE id=1 FOR UPDATE");
    if (db.count("SELECT COUNT(*) FROM users") != 0) return;
    String name = env.getProperty("BOOTSTRAP_ADMIN_USERNAME"),
        secret = env.getProperty("BOOTSTRAP_ADMIN_PASSWORD");
    if (name == null && secret == null) return;
    if (name == null
        || name.isBlank()
        || name.length() > 100
        || secret == null
        || secret.length() < 12)
      throw new IllegalStateException("Explicit valid first-admin bootstrap variables required");
    create(map("username", name, "password", secret, "role", "ADMIN"), null);
  }
}
