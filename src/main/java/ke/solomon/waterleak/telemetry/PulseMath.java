package ke.solomon.waterleak.telemetry;

/** Pure, independently testable pulse conversion. No rounding before decisions. */
public final class PulseMath {
  private PulseMath() {}

  public record Channel(double litres, double lpm) {}

  public static Channel channel(long start, long end, long duration, double k) {
    if (start < 0
        || end < start
        || duration < 1
        || duration > 60000
        || !Double.isFinite(k)
        || k <= 0) throw new IllegalArgumentException("Invalid pulse interval");
    double litres = (end - start) / k, lpm = 60000 * litres / duration;
    if (!Double.isFinite(litres) || !Double.isFinite(lpm))
      throw new IllegalArgumentException("Nonfinite result");
    return new Channel(litres, lpm);
  }
}
