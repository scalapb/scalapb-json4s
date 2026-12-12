package scalapb.json4s

import com.google.protobuf.duration.Duration
import com.google.protobuf.field_mask.FieldMask
import com.google.protobuf.timestamp.Timestamp
import com.google.protobuf.util.JsonFormat.{printer => ProtobufJavaPrinter}
import jsontest.test.WellKnownTest
import org.json4s.jackson.JsonMethods._
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.must.Matchers

class WellKnownTypesSpec extends AnyFlatSpec with Matchers {
  val durationProto = WellKnownTest(duration = Some(Duration(146, 3455)))

  "Duration serializer" should "work" in {
    Durations.writeDuration(Duration(146, 3455)) must be("146.000003455s")
    Durations.writeDuration(Duration(146, 3455000)) must be("146.003455s")
    Durations.writeDuration(Duration(146, 345500000)) must be("146.345500s")
    Durations.writeDuration(Duration(146, 345500000)) must be("146.345500s")
    Durations.writeDuration(Duration(146, 345000000)) must be("146.345s")
    Durations.writeDuration(Duration(146, 0)) must be("146s")
    Durations.writeDuration(Duration(-146, 0)) must be("-146s")
    Durations.writeDuration(Duration(-146, -345)) must be("-146.000000345s")
  }

  "Duration parser" should "work" in {
    Durations.parseDuration("146.000003455s") must be(Duration(146, 3455))
    Durations.parseDuration("146.003455s") must be(Duration(146, 3455000))
    Durations.parseDuration("146.345500s") must be(Duration(146, 345500000))
    Durations.parseDuration("146.345500s") must be(Duration(146, 345500000))
    Durations.parseDuration("146.345s") must be(Duration(146, 345000000))
    Durations.parseDuration("146s") must be(Duration(146, 0))
    Durations.parseDuration("-146s") must be(Duration(-146, 0))
    Durations.parseDuration("-146.000000345s") must be(Duration(-146, -345))
  }

  "duration" should "serialize and parse correctly" in {
    val durationJson = """{
                         |  "duration": "146.000003455s"
                         |}""".stripMargin
    JsonFormat.printer.toJson(durationProto) must be(parse(durationJson))
    JsonFormat.parser.fromJsonString[WellKnownTest](durationJson) must be(
      durationProto
    )
  }

  "Timestamp parser" should "work" in {
    val start = Timestamps.parseTimestamp("0001-01-01T00:00:00Z")
    val end = Timestamps.parseTimestamp("9999-12-31T23:59:59.999999999Z")
    start.seconds must be(Timestamps.TIMESTAMP_SECONDS_MIN)
    start.nanos must be(0)
    end.seconds must be(Timestamps.TIMESTAMP_SECONDS_MAX)
    end.nanos must be(999999999)

    Timestamps.writeTimestamp(start) must be("0001-01-01T00:00:00Z")
    Timestamps.writeTimestamp(end) must be("9999-12-31T23:59:59.999999999Z")

    Timestamps.parseTimestamp("1970-01-01T00:00:00Z") must be(Timestamp(0, 0))
    Timestamps.parseTimestamp("1969-12-31T23:59:59.999Z") must be(
      Timestamp(-1, 999000000)
    )

    Timestamps.writeTimestamp(Timestamp(nanos = 10)) must be(
      "1970-01-01T00:00:00.000000010Z"
    )
    Timestamps.writeTimestamp(Timestamp(nanos = 10000)) must be(
      "1970-01-01T00:00:00.000010Z"
    )
    Timestamps.writeTimestamp(Timestamp(nanos = 10000000)) must be(
      "1970-01-01T00:00:00.010Z"
    )

    Timestamps.writeTimestamp(
      Timestamps.parseTimestamp("1970-01-01T00:00:00.010+08:35")
    ) must be("1969-12-31T15:25:00.010Z")
    Timestamps.writeTimestamp(
      Timestamps.parseTimestamp("1970-01-01T00:00:00.010-08:12")
    ) must be("1970-01-01T08:12:00.010Z")
  }

  it should "reject invalid dates, times, offsets, and fractions in ProtoJSON" in {
    val invalidTimestamps = Seq(
      "0000-01-01T00:00:00Z",
      "02016-01-01T00:00:00Z",
      "2016-9-01T00:00:00Z",
      "2016-09-1T00:00:00Z",
      "2016-00-01T00:00:00Z",
      "2016-04-31T00:00:00Z",
      "2015-02-29T00:00:00Z",
      "2016-09-01T24:00:00Z",
      "2016-09-01T00:60:00Z",
      "2016-09-01T00:00:60Z",
      "2016-09-01T00:00:00+24:00",
      "2016-09-01T00:00:00-00:60",
      "2016-09-01T00:00:00+1:00",
      "2016-09-01T00:00:00.Z",
      "2016-09-01T00:00:00.1234567890Z",
      "2016-09-01T00:00:00.١Z",
      "2016-09-01T00:00:00Zextra",
      "0001-01-01T00:00:00+00:01"
    )
    for (value <- invalidTimestamps) {
      withClue(value + " ") {
        intercept[JsonFormatException] {
          JsonFormat.fromJsonString[WellKnownTest](
            s"""{"timestamp":"$value"}"""
          )
        }
      }
    }
    val valid = """{"timestamp":"2000-02-29T00:00:00.1+23:59"}"""
    val parsed = JsonFormat.fromJsonString[WellKnownTest](valid)
    Timestamps.writeTimestamp(parsed.getTimestamp) must be(
      "2000-02-28T00:01:00.100Z"
    )
  }

  "timestamp" should "serialize and parse correctly" in {
    val timestampJson = """{
                          |  "timestamp": "2016-09-16T12:35:24.375123456Z"
                          |}""".stripMargin
    val timestampProto = WellKnownTest(
      timestamp = Some(Timestamp(seconds = 1474029324, nanos = 375123456))
    )
    JsonFormat.parser.fromJsonString[WellKnownTest](timestampJson) must be(
      timestampProto
    )
    JsonFormat.printer.toJson(timestampProto) must be(parse(timestampJson))
  }

  val fieldMaskJson = """{"mask":"a,b"}"""
  val fieldMaskProto = WellKnownTest(
    mask = Some(FieldMask(paths = Seq("a", "b")))
  )

  "FieldMask" should "print comma separated string" in {
    JsonFormat.printer.toJson(fieldMaskProto) must be(parse(fieldMaskJson))

    // Conform to protobuf-java
    JsonFormat.printer.toJson(fieldMaskProto) must be(
      parse(
        ProtobufJavaPrinter.print(WellKnownTest.toJavaProto(fieldMaskProto))
      )
    )
  }

  it should "parse comma separated string" in {
    JsonFormat.parser.fromJsonString[WellKnownTest](fieldMaskJson) must be(
      fieldMaskProto
    )
  }
}
