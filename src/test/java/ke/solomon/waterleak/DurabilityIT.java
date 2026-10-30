package ke.solomon.waterleak;

import static ke.solomon.waterleak.api.Values.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import ke.solomon.waterleak.storage.Db;
import ke.solomon.waterleak.devices.Registry;
import ke.solomon.waterleak.security.Accounts;
import ke.solomon.waterleak.monitoring.Monitor;
import ke.solomon.waterleak.notifications.Outbox;

class DurabilityIT {
  private ConfigurableApplicationContext start() {
    String url=System.getenv("MYSQL_TEST_URL");
    assertNotNull(url);
    assertTrue(url.matches("jdbc:mysql://127\\.0\\.0\\.1:[0-9]+/water_leak_foundation_test(?:\\?.*)?"));
    return new SpringApplicationBuilder(WaterLeakApplication.class).initializers(c->
        c.getEnvironment().getPropertySources().addFirst(new MapPropertySource("isolated",
            map("spring.datasource.url",url,"spring.datasource.username",System.getenv("MYSQL_TEST_USERNAME"),
                "spring.datasource.password",System.getenv("MYSQL_TEST_PASSWORD"),"server.port",0)))).run();
  }
  @Test void restartKeepsEpisodeAndExpiredJobsHaveBoundedRecovery() throws Exception {
    long alert;
    try(var context=start()) {
      var db=context.getBean(Db.class);
      var accounts=context.getBean(Accounts.class);
      var registry=context.getBean(Registry.class);
      var monitor=context.getBean(Monitor.class);
      var outbox=context.getBean(Outbox.class);
      long actor=id(text(accounts.create(map("username","durability-admin",
          "password","isolated-durability-password","role","ADMIN"),null),"id"));
      @SuppressWarnings("unchecked")
      var deviceDto=(Map<String,Object>)registry.create(map("deviceId","durability-simulator",
          "sectionId","1","sourceType","SIMULATOR","inletModel","synthetic","outletModel","synthetic",
          "timeSourceValidated",true),actor).get("device");
      registry.activate(1,"durability-simulator",actor);
      outbox.settings(map("enabled",true,"mode","FAKE"),actor);
      var tx=new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
      alert=tx.execute(status-> {
        registry.lock(1);
        var device=db.one("SELECT * FROM devices WHERE id=?",id(text(deviceDto,"id")));
        long a=monitor.open(device,"SUSPECTED_LOSS",Instant.now().minusSeconds(2),null,2.0);
        db.update("UPDATE monitoring_states SET active_alert_id=?,state_json=? WHERE section_id=1",a,
            db.json(map("freshMs",1000,"pendingMs",1000,"recoveryMs",1000,"window",List.of(),
                "lastEligibleAt",time(Instant.now()),"staleMs",10000,"detectionState","RECOVERY_PENDING")));
        return a;
      });
      long job=db.count("SELECT id FROM notification_jobs WHERE alert_id=?",alert);
      db.update("UPDATE notification_jobs SET status='IN_PROGRESS',attempts=4,lease_expiry=UTC_TIMESTAMP(3)-INTERVAL 1 SECOND WHERE id=?",job);
      outbox.deliver();
      for(int i=0;i<100 && !"SIMULATED".equals(db.one("SELECT * FROM notification_jobs WHERE id=?",job).get("status"));i++) Thread.sleep(50);
      var recovered=db.one("SELECT * FROM notification_jobs WHERE id=?",job);
      assertEquals("SIMULATED",recovered.get("status"));
      assertEquals(5,number(recovered,"attempts"));
      db.update("UPDATE notification_jobs SET status='IN_PROGRESS',attempts=5,lease_expiry=UTC_TIMESTAMP(3)-INTERVAL 1 SECOND WHERE id=?",job);
      outbox.deliver();
      assertEquals("FAILED",db.one("SELECT * FROM notification_jobs WHERE id=?",job).get("status"));
      var retried=outbox.retry(job,actor);
      assertEquals(0,number(retried,"attempts"));
      assertEquals("PENDING",retried.get("status"));
    }
    try(var restarted=start()) {
      var db=restarted.getBean(Db.class);
      var row=db.one("SELECT * FROM monitoring_states WHERE section_id=1");
      assertEquals(alert,number(row,"active_alert_id"));
      var state=db.object(text(row,"state_json"));
      for(String timer:List.of("freshMs","pendingMs","recoveryMs")) assertEquals(0,number(state,timer));
      assertEquals("QUALITY_UNKNOWN",state.get("detectionState"));
      var episode=db.one("SELECT * FROM alerts WHERE id=?",alert);
      assertNull(episode.get("recovered_at"));
      assertEquals("ACTIVE",episode.get("condition_state"));
      assertTrue(bool(episode,"quality_unknown"));
    }
  }
}
