package scalapb.json4s

import com.google.protobuf.ByteString
import com.google.protobuf.struct.NullValue
import com.google.protobuf.wrappers.{
  BoolValue,
  BytesValue,
  DoubleValue,
  FloatValue,
  Int32Value,
  Int64Value,
  UInt32Value,
  UInt64Value
}
import jsontest.oneof.OneOf
import jsontest.test.MyEnum
import jsontest.test.MyTest
import org.json4s.JsonAST._
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.must.Matchers

class ParsingConformanceSpec extends AnyFlatSpec with Matchers {
  "Bytes parsing" should "accept both Base64 alphabets with and without padding" in {
    val expected = ByteString.copyFrom(Array(0xfb.toByte, 0xff.toByte))
    for (encoded <- Seq("+/8=", "+/8", "-_8=", "-_8")) {
      JsonFormat
        .fromJsonString[BytesValue]("\"" + encoded + "\"")
        .value must be(expected)
      val javaValue = com.google.protobuf.BytesValue.newBuilder()
      com.google.protobuf.util.JsonFormat
        .parser()
        .merge("\"" + encoded + "\"", javaValue)
      javaValue.getValue must be(expected)
    }
    intercept[JsonFormatException](
      JsonFormat.fromJsonString[BytesValue]("\"%%%\"")
    )
  }

  "NullValue parsing" should "preserve oneof presence and detect overlap" in {
    val parsed = JsonFormat.fromJsonString[OneOf]("""{"nullValue":null}""")
    parsed.field must be(OneOf.Field.NullValue(NullValue.NULL_VALUE))
    JsonFormat.toJson(parsed) must be(JObject("nullValue" -> JNull))
    val javaValue = jsontest.Oneof.OneOf.newBuilder()
    com.google.protobuf.util.JsonFormat
      .parser()
      .merge("""{"nullValue":null}""", javaValue)
    OneOf.fromJavaProto(javaValue.build()) must be(parsed)
    intercept[JsonFormatException] {
      JsonFormat.fromJsonString[OneOf]("""{"primitive":"x","nullValue":null}""")
    }
  }

  "Quoted boolean parsing" should "reject quoted wrapper values" in {
    for (json <- Seq("\"true\"", "\"false\"")) {
      intercept[JsonFormatException](JsonFormat.fromJsonString[BoolValue](json))
    }
    JsonFormat.fromJsonString[BoolValue]("true").value must be(true)
    JsonFormat.fromJsonString[BoolValue]("false").value must be(false)
  }

  "Quoted number parsing" should "require ASCII digits in scalar wrappers" in {
    for (number <- Seq("١٢", "１２", "1.٢", "1e２")) {
      val json = s""""$number""""
      intercept[JsonFormatException](
        JsonFormat.fromJsonString[Int32Value](json)
      )
      intercept[JsonFormatException](
        JsonFormat.fromJsonString[Int64Value](json)
      )
      intercept[JsonFormatException](
        JsonFormat.fromJsonString[UInt32Value](json)
      )
      intercept[JsonFormatException](
        JsonFormat.fromJsonString[UInt64Value](json)
      )
      intercept[JsonFormatException](
        JsonFormat.fromJsonString[FloatValue](json)
      )
      intercept[JsonFormatException](
        JsonFormat.fromJsonString[DoubleValue](json)
      )
    }
    JsonFormat.fromJsonString[Int64Value](""""1.2e2"""").value must be(120L)
    JsonFormat.fromJsonString[DoubleValue](""""1.2e-2"""").value must be(0.012)
    JsonFormat.fromJsonString[DoubleValue](""""Infinity"""").value must be(
      Double.PositiveInfinity
    )
  }

  "Enum formatters" should "support application-defined JSON names independently of Edition 2026" in {
    val custom = "a\"b"
    val registry = JsonFormat.DefaultRegistry.registerEnumFormatter[MyEnum](
      (_, value) => JString(if (value.number == 1) custom else value.name),
      (parser, value) =>
        if (value == JString(custom))
          MyEnum.scalaDescriptor.findValueByNumber(1)
        else parser.defaultEnumParser(MyEnum.scalaDescriptor, value)
    )
    val parser = new Parser().withFormatRegistry(registry)
    val printer = new Printer().withFormatRegistry(registry)
    val message = MyTest(optEnum = Some(MyEnum.V1))
    printer.toJson(message) must be(JObject("optEnum" -> JString(custom)))
    parser.fromJson[MyTest](printer.toJson(message)) must be(message)
    parser.fromJson[MyTest](JObject("optEnum" -> JString("V1"))) must be(
      message
    )
  }
}
