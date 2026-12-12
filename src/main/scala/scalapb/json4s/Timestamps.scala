package scalapb.json4s

import java.text.SimpleDateFormat
import java.util.{Date, GregorianCalendar, Locale, TimeZone}

import com.google.protobuf.TextFormat.ParseException
import com.google.protobuf.timestamp.Timestamp

object Timestamps {
  // Timestamp for "0001-01-01T00:00:00Z"
  val TIMESTAMP_SECONDS_MIN = -62135596800L
  val TIMESTAMP_SECONDS_MAX = 253402300799L
  val MILLIS_PER_SECOND = 1000
  val MICROS_PER_SECOND = 1000000
  val NANOS_PER_SECOND = 1000000000
  val NANOS_PER_MILLISECOND = 1000000
  val NANOS_PER_MICROSECOND = 1000

  private val timestampFormat: ThreadLocal[SimpleDateFormat] =
    new ThreadLocal[SimpleDateFormat] {
      override def initialValue(): SimpleDateFormat = {
        val sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT)
        val calendar =
          new GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.ROOT)
        calendar.setGregorianChange(new Date(Long.MinValue))
        sdf.setCalendar(calendar)
        sdf.setLenient(false)
        sdf
      }
    }

  def isValid(ts: Timestamp): Boolean =
    (ts.seconds >= TIMESTAMP_SECONDS_MIN &&
      ts.seconds <= TIMESTAMP_SECONDS_MAX &&
      ts.nanos >= 0 &&
      ts.nanos < NANOS_PER_SECOND)

  def checkValid(ts: Timestamp): Timestamp = {
    require(isValid(ts), "Timestamp is not valid.")
    ts
  }

  def formatNanos(nanos: Int): String = {
    // Determine whether to use 3, 6, or 9 digits for the nano part.
    if (nanos % NANOS_PER_MILLISECOND == 0) {
      String.format(Locale.ROOT, "%03d", Int.box(nanos / NANOS_PER_MILLISECOND))
    } else if (nanos % NANOS_PER_MICROSECOND == 0) {
      String.format(Locale.ROOT, "%06d", Int.box(nanos / NANOS_PER_MICROSECOND))
    } else {
      String.format(Locale.ROOT, "%09d", Int.box(nanos))
    }
  }

  def writeTimestamp(ts: Timestamp): String = {
    checkValid(ts)

    val result = new StringBuilder
    val date = new Date(ts.seconds * Timestamps.MILLIS_PER_SECOND)
    result.append(timestampFormat.get.format(date))
    if (ts.nanos != 0) {
      result.append(".")
      result.append(formatNanos(ts.nanos))
    }
    result.append("Z")
    result.toString
  }

  private val offsetPattern = """([+-])([01][0-9]|2[0-3]):([0-5][0-9])""".r
  private val timestampPattern =
    """([0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2})(?:\.([0-9]{1,9}))?(Z|[+-][0-9]{2}:[0-9]{2})""".r

  def parseTimezoneOffset(s: String): Long =
    s match {
      case "Z"                                 => 0L
      case offsetPattern(sign, hours, minutes) =>
        val seconds = hours.toLong * 3600 + minutes.toLong * 60
        if (sign == "-") -seconds else seconds
      case _ =>
        throw new ParseException(
          s"Failed to parse timestamp: invalid offset value: '$s'"
        )
    }

  def parseTimestamp(value: String): Timestamp =
    value match {
      case timestampPattern(dateTime, fraction, offset) =>
        val offsetSeconds = parseTimezoneOffset(offset)
        val date = timestampFormat.get().parse(dateTime)
        val seconds = date.getTime / MILLIS_PER_SECOND - offsetSeconds
        val nanos = if (fraction == null) 0 else Durations.parseNanos(fraction)
        normalizedTimestamp(seconds, nanos)
      case _ => throw new ParseException("Failed to parse timestamp.")
    }

  def normalizedTimestamp(seconds: Long, nanos: Int): Timestamp = {
    val (ns, nn) =
      if (nanos <= -NANOS_PER_SECOND || nanos >= NANOS_PER_SECOND) {
        (seconds + nanos / NANOS_PER_SECOND, nanos % NANOS_PER_SECOND)
      } else (seconds, nanos)

    val (ns2, nn2) =
      if (nn < 0) (seconds - 1, nanos + NANOS_PER_SECOND)
      else (ns, nn)

    checkValid(Timestamp(seconds = ns2, nanos = nn2))
  }
}
