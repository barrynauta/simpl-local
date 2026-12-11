package eu.simpl.offboarding.domain;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Expiry of a forced request (F3, A36, D112): local time of day kept on the third working day. */
public final class WorkingDays {
  private WorkingDays() {}

  public static Instant expiry(Instant requestedAt, ZoneId zone, int workingDays, Duration fixedPeriod) {
    if (fixedPeriod != null) {
      return requestedAt.plus(fixedPeriod);
    }
    LocalDateTime start = LocalDateTime.ofInstant(requestedAt, zone);
    if (isWeekend(start.getDayOfWeek())) {
      LocalDateTime d = start.toLocalDate().atStartOfDay();
      while (isWeekend(d.getDayOfWeek())) {
        d = d.plusDays(1);
      }
      start = d;
    }
    LocalDateTime end = start;
    int added = 0;
    while (added < workingDays) {
      end = end.plusDays(1);
      if (!isWeekend(end.getDayOfWeek())) {
        added++;
      }
    }
    return ZonedDateTime.of(end, zone).toInstant();
  }

  static boolean isWeekend(DayOfWeek d) {
    return d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY;
  }
}
