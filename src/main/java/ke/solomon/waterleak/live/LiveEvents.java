package ke.solomon.waterleak.live;

import static ke.solomon.waterleak.api.Values.*;

import java.time.Instant;
import ke.solomon.waterleak.storage.Db;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.*;

/** Assign ordering inside the transaction and publish only after commit. */
@Service
public class LiveEvents {
  private final Db db;
  private final SimpMessagingTemplate socket;

  public LiveEvents(Db d, SimpMessagingTemplate s) {
    db = d;
    socket = s;
  }

  public void publish(String type, String resource, String source, Object payload) {
    db.update(
        "UPDATE pipeline_sections SET commit_event_sequence=commit_event_sequence+1 WHERE id=1");
    long sequence = db.count("SELECT commit_event_sequence FROM pipeline_sections WHERE id=1");
    var event =
        map(
            "eventId",
            Long.toString(sequence),
            "eventType",
            type,
            "sectionId",
            "1",
            "occurredAt",
            time(Instant.now()),
            "sourceType",
            source,
            "payload",
            payload);
    if (type.equals("MEASUREMENT")) event.put("sampleId", resource);
    if (type.equals("ALERT")) event.put("alertId", resource);
    String topic =
        "/topic/sections/1/"
            + (type.equals("MEASUREMENT")
                ? "measurements"
                : type.equals("ALERT") ? "alerts" : "status");
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          public void afterCommit() {
            try {
              socket.convertAndSend(topic, (Object) event);
            } catch (RuntimeException ignored) {
              /* Browser refetches snapshot after a gap. */
            }
          }
        });
  }
}
