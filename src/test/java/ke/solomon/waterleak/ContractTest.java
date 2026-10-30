package ke.solomon.waterleak;

import static ke.solomon.waterleak.api.Values.map;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import ke.solomon.waterleak.api.*;
import org.springframework.mock.web.*;

class ContractTest {
  private final Contracts contracts = new Contracts();
  ContractTest() throws Exception {}
  private Map<String,Object> sample() {
    return map("sequence",0,"intervalStartMs",0,"intervalEndMs",1000,
        "inletStartCount",0,"inletEndCount",45,"outletStartCount",0,"outletEndCount",45,
        "clockSynchronized",false);
  }
  private Map<String,Object> batch(Map<String,Object> sample) {
    return map("schemaVersion",1,"deviceId","lab","bootId",UUID.randomUUID().toString(),
        "sourceType","SIMULATOR","deliveryMode","LIVE","samples",List.of(sample));
  }
  @Test void diagnosticsMayOmitClockButNotInventPressure() {
    contracts.check("TelemetryBatch",batch(sample()));
    var b=batch(sample()); b.put("pressure",10);
    assertThrows(ApiException.class,()->contracts.check("TelemetryBatch",b));
  }
  @Test void countersMustBeExactBoundedIntegers() {
    var floating=sample(); floating.put("inletEndCount",45.0);
    assertThrows(ApiException.class,()->contracts.check("TelemetryBatch",batch(floating)));
    var overflow=sample(); overflow.put("sequence",9007199254740992L);
    assertThrows(ApiException.class,()->contracts.check("TelemetryBatch",batch(overflow)));
  }
  @Test void batchesAndIdentifiersAreBounded() {
    var b=batch(sample()); b.put("samples",Collections.nCopies(61,sample()));
    assertThrows(ApiException.class,()->contracts.check("TelemetryBatch",b));
    var bad=batch(sample()); bad.put("bootId","not-a-uuid");
    assertThrows(ApiException.class,()->contracts.check("TelemetryBatch",bad));
  }
  @Test void boundaryChecksChunkedSizeAndOrigin() throws Exception {
    var filter=new RequestBoundary();
    var req=new MockHttpServletRequest("POST","/api/v1/telemetry/batches");
    req.setContent(new byte[131073]);
    var res=new MockHttpServletResponse();
    filter.doFilter(req,res,(q,r)->fail("Oversized body reached controller"));
    assertEquals(413,res.getStatus());
    var cross=new MockHttpServletRequest("POST","/api/v1/auth/login");
    cross.addHeader("Origin","https://other.example");
    var denied=new MockHttpServletResponse();
    filter.doFilter(cross,denied,(q,r)->fail("Cross-origin request reached controller"));
    assertEquals(403,denied.getStatus());
  }
}
