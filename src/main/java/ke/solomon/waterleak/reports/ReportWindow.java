package ke.solomon.waterleak.reports;

import static ke.solomon.waterleak.api.Values.*;

import java.time.Instant;
import java.util.*;

/** Whole-interval coverage accumulator. Boundary pulses are never interpolated. */
public class ReportWindow {
  public final long from, to;
  private long cursor, validMs, boundaryMs, boundaryEnd;
  private double inlet,
      outlet,
      imin = Double.POSITIVE_INFINITY,
      imax,
      omin = Double.POSITIVE_INFINITY,
      omax;
  private final List<Map<String, Object>> gaps = new ArrayList<>();

  public ReportWindow(long from, long to) {
    if (from >= to) throw new IllegalArgumentException();
    this.from = from;
    this.to = to;
    cursor = from;
    boundaryEnd = from;
  }

  public void add(long start, long end, boolean valid, double iv, double ov, double iq, double oq) {
    if (end <= from || start >= to) return;
    long a = Math.max(start, from), b = Math.min(end, to);
    if (start < from || end > to) {
      boundaryMs += Math.max(0, b - Math.max(a, boundaryEnd));
      boundaryEnd = Math.max(boundaryEnd, b);
    }
    if (a < cursor) return;
    if (a > cursor) gap(cursor, a, "MISSING");
    if (start < from || end > to) gap(a, b, "BOUNDARY");
    else if (!valid) gap(a, b, "QUALITY");
    else {
      validMs += end - start;
      inlet += iv;
      outlet += ov;
      imin = Math.min(imin, iq);
      imax = Math.max(imax, iq);
      omin = Math.min(omin, oq);
      omax = Math.max(omax, oq);
    }
    cursor = b;
  }

  private void gap(long a, long b, String reason) {
    if (!gaps.isEmpty()) {
      var last = gaps.get(gaps.size() - 1);
      if (last.get("to").equals(time(Instant.ofEpochMilli(a)))
          && last.get("reason").equals(reason)) {
        last.put("to", time(Instant.ofEpochMilli(b)));
        return;
      }
    }
    if (gaps.size() >= 2000)
      throw new ke.solomon.waterleak.api.ApiException(
          400, "Too many coverage gaps; use a smaller reporting range");
    gaps.add(
        map(
            "from",
            time(Instant.ofEpochMilli(a)),
            "to",
            time(Instant.ofEpochMilli(b)),
            "reason",
            reason));
  }

  public Map<String, Object> coverage() {
    var copy = new ArrayList<>(gaps);
    if (cursor < to)
      copy.add(
          map(
              "from",
              time(Instant.ofEpochMilli(cursor)),
              "to",
              time(Instant.ofEpochMilli(to)),
              "reason",
              "MISSING"));
    return map(
        "validCoverageMs",
        validMs,
        "requestedDurationMs",
        to - from,
        "boundaryExcludedMs",
        boundaryMs,
        "coverageFraction",
        (double) validMs / (to - from),
        "gaps",
        copy);
  }

  private Double measured(double v) {
    return validMs == 0 ? null : v;
  }

  public Map<String, Object> totals() {
    return map(
        "coverage",
        coverage(),
        "observedInletLitres",
        measured(inlet),
        "observedOutletLitres",
        measured(outlet),
        "observedSignedDifferenceLitres",
        measured(inlet - outlet),
        "inletMeanLpm",
        measured(validMs == 0 ? 0 : 60000 * inlet / validMs),
        "outletMeanLpm",
        measured(validMs == 0 ? 0 : 60000 * outlet / validMs),
        "wholePeriodInletLitres",
        validMs == to - from ? inlet : null,
        "wholePeriodOutletLitres",
        validMs == to - from ? outlet : null,
        "wholePeriodSignedDifferenceLitres",
        validMs == to - from ? inlet - outlet : null);
  }

  public Map<String, Object> bucket() {
    var t = totals();
    return map(
        "from",
        time(Instant.ofEpochMilli(from)),
        "to",
        time(Instant.ofEpochMilli(to)),
        "coverage",
        t.get("coverage"),
        "inletMeanLpm",
        t.get("inletMeanLpm"),
        "outletMeanLpm",
        t.get("outletMeanLpm"),
        "inletMinLpm",
        measured(imin),
        "inletMaxLpm",
        measured(imax),
        "outletMinLpm",
        measured(omin),
        "outletMaxLpm",
        measured(omax),
        "observedInletLitres",
        t.get("observedInletLitres"),
        "observedOutletLitres",
        t.get("observedOutletLitres"),
        "signedDifferenceLitres",
        t.get("observedSignedDifferenceLitres"));
  }
}
