package scalapb.json4s

import jsontest.test.{MyTest, WellKnownTest}
import jsontest.test3.Wrapper
import org.json4s.{JInt, JString}
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.must.Matchers

class ParsingErrorsSpec extends AnyFlatSpec with Matchers {
  private def failure(
      json: String,
      parser: Parser = new Parser()
  ): JsonFormatException =
    intercept[JsonFormatException](parser.fromJsonString[MyTest](json))

  private val objectError =
    "Expected an object for jsontest.MyTest, found JInt(39)"

  "Parsing errors" should "identify the expected root message type" in {
    val ex = failure("39")
    ex.getMessage must be(objectError)
    ex.getCause must be(null)
  }

  it should "use proto field names for either accepted JSON spelling" in {
    Seq("optMessage", "opt_message").foreach { name =>
      val ex = failure(s"""{"$name":39}""")
      ex.getMessage must be(s"Failed parsing field opt_message: $objectError")
      ex.getCause.getMessage must be(objectError)
    }
  }

  it should "render a nested path once and retain every cause" in {
    val ex = failure("""{"optMessage":{"optMessage":39}}""")
    ex.getMessage must be(
      s"Failed parsing field opt_message.opt_message: $objectError"
    )
    ex.getCause.getMessage must be(
      s"Failed parsing field opt_message: $objectError"
    )
    ex.getCause.getCause.getMessage must be(objectError)
  }

  it should "locate repeated elements and nested fields" in {
    failure("""{"repMessage":[{}, {"optMessage":39}]}""").getMessage must be(
      s"Failed parsing field rep_message[1].opt_message: $objectError"
    )
  }

  it should "locate map values using their keys" in {
    failure("""{"intToMytest":{"12":{"optMessage":39}}}""").getMessage must be(
      s"""Failed parsing field int_to_mytest["12"].opt_message: $objectError"""
    )
  }

  it should "locate map entries in key-value-pair mode" in {
    failure(
      """{"intToMytest":[{"key":12,"value":39}]}""",
      new Parser().mapEntriesAsKeyValuePairs
    ).getMessage must be(
      s"Failed parsing field int_to_mytest[0].value: $objectError"
    )
  }

  it should "escape map keys in paths" in {
    val ex = failure("""{"stringToBool":{"a\"b\\c":39}}""")
    ex.getMessage must startWith(
      "Failed parsing field string_to_bool[\"a\\\"b\\\\c\"]: "
    )
  }

  it should "include primitive and enum leaves in nested paths" in {
    failure("""{"optMessage":{"foobar":{}}}""").getMessage must startWith(
      "Failed parsing field opt_message.foobar: "
    )
    failure(
      """{"optMessage":{"optEnum":"INVALID"}}"""
    ).getMessage must startWith(
      "Failed parsing field opt_message.opt_enum: "
    )
  }

  it should "identify invalid collection containers" in {
    failure("""{"repMessage":39}""").getMessage must startWith(
      "Failed parsing field rep_message: Expected an array"
    )
    failure("""{"intToMytest":39}""").getMessage must startWith(
      "Failed parsing field int_to_mytest: Expected an object for map field"
    )
  }

  it should "retain unknown-field and oneof diagnostics" in {
    failure("""{"optMessage":{"unknown":39}}""").getMessage must be(
      "Failed parsing field opt_message: Cannot find field: unknown in message jsontest.MyTest"
    )
    failure(
      """{"optMessage":{"trick":1,"treat":{}}}"""
    ).getMessage must startWith(
      "Failed parsing field opt_message: Overlapping field"
    )
  }

  it should "add context to well-known-type and wrapper failures" in {
    intercept[JsonFormatException] {
      new Parser().fromJsonString[WellKnownTest]("""{"duration":39}""")
    }.getMessage must be("Failed parsing field duration: Expected a string.")
    intercept[JsonFormatException] {
      new Parser().fromJsonString[Wrapper]("""{"wBool":39}""")
    }.getMessage must startWith("Failed parsing field w_bool: ")
  }

  it should "preserve the original custom formatter exception by identity" in {
    val original = new JsonFormatException(
      "custom failure",
      new IllegalArgumentException("cause")
    )
    val registry = JsonFormat.DefaultRegistry
      .registerMessageFormatter[com.google.protobuf.duration.Duration](
        (_, _) => JString("unused"),
        (_, _) => throw original
      )
    // A custom parser at the root has no field path to add.
    val parser = new Parser().withFormatRegistry(registry)
    intercept[JsonFormatException](
      parser.fromJson[com.google.protobuf.duration.Duration](JInt(39))
    ) must be theSameInstanceAs original
    val nested = intercept[JsonFormatException] {
      parser.fromJsonString[WellKnownTest]("""{"duration":39}""")
    }
    nested.getMessage must be("Failed parsing field duration: custom failure")
    nested.getCause must be theSameInstanceAs original
    nested.getCause.getCause must be theSameInstanceAs original.getCause
  }

  it should "leave unrelated custom formatter exceptions unchanged" in {
    val original = new IllegalArgumentException("custom failure")
    val registry = JsonFormat.DefaultRegistry
      .registerMessageFormatter[com.google.protobuf.duration.Duration](
        (_, _) => JString("unused"),
        (_, _) => throw original
      )
    intercept[IllegalArgumentException] {
      new Parser()
        .withFormatRegistry(registry)
        .fromJsonString[WellKnownTest]("""{"duration":39}""")
    } must be theSameInstanceAs original
  }

  it should "retain successful parsing, nulls and parser reuse after failures" in {
    val parser = new Parser()
    failure("""{"repMessage":[39]}""", parser)
    parser.fromJsonString[MyTest](
      """{"optMessage":null,"repMessage":[{}],"intToMytest":{"12":{}}}"""
    ) must be(
      MyTest(repMessage = Seq(MyTest()), intToMytest = Map(12 -> MyTest()))
    )
    parser.ignoringUnknownFields.fromJsonString[MyTest](
      """{"optMessage":{"unknown":39}}"""
    ) must be(
      MyTest(optMessage = Some(MyTest()))
    )
    failure("""{"optMessage":39}""", parser).getMessage must be(
      s"Failed parsing field opt_message: $objectError"
    )
  }
}
