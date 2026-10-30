package ke.solomon.waterleak;

import static org.junit.jupiter.api.Assertions.*;

import ke.solomon.waterleak.reports.ReportWindow;
import ke.solomon.waterleak.reports.Reports;
import ke.solomon.waterleak.telemetry.PulseMath;
import org.junit.jupiter.api.Test;

class CalculationTest {
  @Test
  void pulseFixtureAndFiniteBounds() {
    var i = PulseMath.channel(0, 45, 1000, 450);
    var o = PulseMath.channel(0, 30, 1000, 450);
    assertEquals(.1, i.litres(), 1e-12);
    assertEquals(6, i.lpm(), 1e-12);
    assertEquals(4, o.lpm(), 1e-12);
    assertEquals(2, 60 * (i.litres() - o.litres()), 1e-12);
    assertThrows(IllegalArgumentException.class, () -> PulseMath.channel(2, 1, 1000, 450));
    assertThrows(
        IllegalArgumentException.class, () -> PulseMath.channel(0, 1, 1, Double.MIN_VALUE));
  }

  @Test
  void weightedRatesAndSignedDifference() {
    var w = new ReportWindow(0, 4000);
    w.add(0, 1000, true, .1, .2, 6, 12);
    w.add(1000, 4000, true, .6, .6, 12, 12);
    var v = w.totals();
    assertEquals(10.5, (Double) v.get("inletMeanLpm"), 1e-12);
    assertEquals(-.1, (Double) v.get("wholePeriodSignedDifferenceLitres"), 1e-12);
  }

  @Test
  void boundariesAndInvalidIntervalsNeverBecomeZero() {
    var w = new ReportWindow(500, 3500);
    w.add(0, 1000, true, .1, .1, 6, 6);
    w.add(1000, 2000, true, .1, .1, 6, 6);
    w.add(2000, 3000, false, 0, 0, 0, 0);
    w.add(3000, 4000, true, .1, .1, 6, 6);
    assertEquals(1000L, w.coverage().get("validCoverageMs"));
    assertEquals(1000L, w.coverage().get("boundaryExcludedMs"));
    assertNull(w.totals().get("wholePeriodInletLitres"));
    assertNull(new ReportWindow(0, 1000).totals().get("observedInletLitres"));
  }

  @Test
  void csvTextInjectionIsEscaped() {
    assertEquals("\"'=HYPERLINK(1)\"", Reports.csvCell("=HYPERLINK(1)"));
    assertEquals("\"-2\"", Reports.csvCell(-2));
  }
}
