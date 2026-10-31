package ke.solomon.waterleak.notifications;

import static ke.solomon.waterleak.api.Values.*;

import java.security.Principal;
import java.util.*;
import ke.solomon.waterleak.api.*;
import ke.solomon.waterleak.security.Accounts;
import ke.solomon.waterleak.storage.Db;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class NotificationController {
  private final Db db;
  private final Outbox outbox;
  private final Contracts contracts;
  private final Accounts accounts;

  public NotificationController(Db d, Outbox o, Contracts c, Accounts a) {
    db = d;
    outbox = o;
    contracts = c;
    accounts = a;
  }

  @GetMapping("/notification-settings")
  Object settings() {
    return outbox.settings();
  }

  @PutMapping("/notification-settings")
  Object settings(@RequestBody Map<String, Object> b, Principal p) {
    return outbox.settings(
        contracts.check("NotificationSettingsUpdate", b),
        number(accounts.enabled(p.getName()), "id"));
  }

  @GetMapping("/notification-jobs")
  Object jobs(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
    return Pages.read(db, "notification_jobs", page, size, outbox::dto);
  }

  @PostMapping("/notification-jobs/{id}/retry")
  Object retry(@PathVariable String id, Principal p) {
    return outbox.retry(id(id), number(accounts.enabled(p.getName()), "id"));
  }
}
