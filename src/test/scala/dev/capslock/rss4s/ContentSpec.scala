package dev.capslock.rss4s

import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers
import scala.io.Source


class ContentSpec extends AnyFunSpec, Matchers:
  private val ContentModule = "http://purl.org/rss/1.0/modules/content/"

  private def rss20(itemBody: String): String =
    s"""<rss version="2.0" xmlns:content="$ContentModule"><channel><title>t</title>
       |<item><title>i</title><description>summary</description>$itemBody</item></channel></rss>""".stripMargin

  private def rss10(itemBody: String): String =
    s"""<rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#" xmlns="http://purl.org/rss/1.0/"
       |  xmlns:content="$ContentModule">
       |<channel rdf:about="https://example.com/"><title>t</title></channel>
       |<item rdf:about="https://example.com/1"><title>i</title>$itemBody</item></rdf:RDF>""".stripMargin

  private def atom(entryBody: String): String =
    s"""<feed xmlns="http://www.w3.org/2005/Atom"><title>t</title>
       |<entry><title>i</title><summary>summary</summary>$entryBody</entry></feed>""".stripMargin

  // Returns the content of the first item that parseFeed reads from `document`.
  private def content(document: String, options: ParseOptions = ParseOptions()): Option[String] =
    parseFeed(document, options).toOption.flatMap(_.items.headOption).flatMap(_.content)

  describe("given an RSS 2.0 item"):
    it("returns the text of content:encoded as it is"):
      content(rss20("<content:encoded><![CDATA[<p>body</p>]]></content:encoded>")) shouldBe Some(
        "<p>body</p>"
      )

    it("returns None without content:encoded, and keeps the description"):
      val item = parseFeed(rss20("")).toOption.flatMap(_.items.headOption)
      item.map(i => (i.content, i.description)) shouldBe Some((None, Some("summary")))

    it("returns None for an empty content:encoded"):
      content(rss20("<content:encoded></content:encoded>")) shouldBe None

    it("takes the first content:encoded"):
      content(
        rss20("<content:encoded>first</content:encoded><content:encoded>second</content:encoded>")
      ) shouldBe
        Some("first")

  describe("given an RSS 1.0 item"):
    it("returns the text of content:encoded as it is"):
      content(rss10("<content:encoded><![CDATA[<p>body</p>]]></content:encoded>")) shouldBe Some(
        "<p>body</p>"
      )

  describe("given an Atom entry"):
    it("escapes &, < and > of content without a type"):
      content(atom("<content>a &lt; b &amp;&amp; c &gt; d</content>")) shouldBe Some(
        "a &lt; b &amp;&amp; c &gt; d"
      )

    it("escapes &, < and > of content of type text"):
      content(atom("""<content type="text">a &lt; b</content>""")) shouldBe Some("a &lt; b")

    it("returns the text of content of type html as it is"):
      content(atom("""<content type="html">&lt;p&gt;body&lt;/p&gt;</content>""")) shouldBe Some(
        "<p>body</p>"
      )

    it("returns the markup inside the div of content of type xhtml"):
      val body = """<div xmlns="http://www.w3.org/1999/xhtml"><p>body <b>bold</b></p></div>"""
      content(atom(s"""<content type="xhtml">$body</content>""")) shouldBe Some(
        "<p>body <b>bold</b></p>"
      )

    it("removes element prefixes from content of type xhtml"):
      val body = """<x:div xmlns:x="http://www.w3.org/1999/xhtml"><x:p>body</x:p></x:div>"""
      content(atom(s"""<content type="xhtml">$body</content>""")) shouldBe Some("<p>body</p>")

    it("returns None for content with a src attribute"):
      content(atom("""<content type="html" src="https://example.com/body.html"/>""")) shouldBe None

    it("returns None for content of a media type"):
      content(atom("""<content type="image/png">iVBORw0KGgo=</content>""")) shouldBe None

    it("returns None for empty content"):
      content(atom("""<content type="html"></content>""")) shouldBe None

    it("reads the content of a feed published by Hatena Blog"):
      val source = Source.fromResource("hatena-atom.xml", getClass.getClassLoader)
      val document =
        try source.mkString
        finally source.close()
      parseFeed(document).map(_.items.forall(_.content.exists(_.nonEmpty))) shouldBe Right(true)

  describe("given options that exclude content"):
    val options = ParseOptions(
      includeContent = false
    )

    it("returns None for RSS 2.0 and keeps the other fields"):
      val document = rss20("<content:encoded>body</content:encoded>")
      parseFeed(document, options) shouldBe parseFeed(document).map(f =>
        f.copy(
          items = f.items.map(
            _.copy(
              content = None
            )
          )
        )
      )

    it("returns None for RSS 1.0"):
      content(rss10("<content:encoded>body</content:encoded>"), options) shouldBe None

    it("returns None for Atom"):
      content(atom("""<content type="html">body</content>"""), options) shouldBe None
end ContentSpec
