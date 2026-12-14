package dev.capslock.rss4s

import com.sun.net.httpserver.HttpServer
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.InetSocketAddress
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicInteger
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers
import org.scalatest.BeforeAndAfterAll


/** Checks that parseFeed sends no request for resources a document refers to, which would allow SSRF. */
class ExternalResourceSpec extends AnyFunSpec, Matchers, BeforeAndAfterAll:
  // A local HTTP server that counts the requests it receives and answers each with a small DTD.
  private val requests = AtomicInteger(0)
  private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
  server.createContext(
    "/",
    exchange => {
      requests.incrementAndGet()
      val body = """<!ENTITY fetched "fetched">""".getBytes
      exchange.sendResponseHeaders(200, body.length.toLong)
      exchange.getResponseBody.write(body)
      exchange.close()
    },
  )

  override def beforeAll(): Unit = server.start()
  override def afterAll(): Unit = server.stop(0)

  private def url = s"http://127.0.0.1:${server.getAddress.getPort}/resource"

  // Returns the result of `parse` and the number of requests the server received meanwhile.
  private def countingRequests(
      parse: => Either[ParseFeedError, Feed]
  ): (Either[ParseFeedError, Feed], Int) =
    val before = requests.get
    val result = parse
    (result, requests.get - before)

  private def parseCountingRequests(input: String): (Either[ParseFeedError, Feed], Int) =
    countingRequests(parseFeed(input))

  private val channel = "<channel><title>t</title></channel>"

  describe("given the local server used by these tests"):
    it("counts a request sent to it, so that a count of zero below means no request was sent"):
      val before = requests.get
      HttpClient
        .newHttpClient()
        .send(HttpRequest.newBuilder(URI(url)).build(), HttpResponse.BodyHandlers.discarding())
      requests.get - before shouldBe 1

  describe("given a document that refers to an external DTD"):
    it("reads a DOCTYPE with a system identifier without fetching it"):
      val (result, sent) =
        parseCountingRequests(s"""<!DOCTYPE rss SYSTEM "$url"><rss>$channel</rss>""")
      result.map(_.title) shouldBe Right("t")
      sent shouldBe 0

    it("reads a DOCTYPE with a public identifier without fetching it"):
      val (result, sent) = parseCountingRequests(
        s"""<!DOCTYPE rss PUBLIC "-//X//DTD X//EN" "$url"><rss>$channel</rss>"""
      )
      result.map(_.title) shouldBe Right("t")
      sent shouldBe 0

  describe("given a document that refers to an external entity"):
    it("returns InvalidXml for a general entity without fetching it"):
      val (result, sent) = parseCountingRequests(
        s"""<!DOCTYPE rss [<!ENTITY e SYSTEM "$url">]><rss><channel><title>&e;</title></channel></rss>"""
      )
      result shouldBe Left(ParseFeedError.InvalidXml)
      sent shouldBe 0

    it("returns InvalidXml for a parameter entity without fetching it"):
      val (result, sent) = parseCountingRequests(
        s"""<!DOCTYPE rss [<!ENTITY % p SYSTEM "$url"> %p;]><rss>$channel</rss>"""
      )
      result shouldBe Left(ParseFeedError.InvalidXml)
      sent shouldBe 0

  describe("given a document that refers to other external resources"):
    it("ignores XInclude"):
      val (result, sent) = parseCountingRequests(
        s"""<rss xmlns:xi="http://www.w3.org/2001/XInclude"><channel><title>t</title><xi:include href="$url"/></channel></rss>"""
      )
      result.map(_.title) shouldBe Right("t")
      sent shouldBe 0

    it("ignores an XML Schema location"):
      val (result, sent) = parseCountingRequests(
        s"""<rss xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:noNamespaceSchemaLocation="$url">$channel</rss>"""
      )
      result.map(_.title) shouldBe Right("t")
      sent shouldBe 0

    it("ignores a stylesheet processing instruction"):
      val (result, sent) = parseCountingRequests(
        s"""<?xml-stylesheet type="text/xsl" href="$url"?><rss>$channel</rss>"""
      )
      result.map(_.title) shouldBe Right("t")
      sent shouldBe 0

  describe("given a document as bytes"):
    it("reads a DOCTYPE with a system identifier without fetching it"):
      val input = s"""<!DOCTYPE rss SYSTEM "$url"><rss>$channel</rss>"""
      val (result, sent) = countingRequests(parseFeed(input.getBytes(StandardCharsets.UTF_8)))
      result.map(_.title) shouldBe Right("t")
      sent shouldBe 0
end ExternalResourceSpec
