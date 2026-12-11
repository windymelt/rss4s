package dev.capslock.rss4s.internal

import javax.xml.parsers.SAXParser
import javax.xml.parsers.SAXParserFactory
import javax.xml.XMLConstants
import scala.util.Try
import scala.xml.Elem
import scala.xml.XML


/** Loads XML documents without touching files or the network. */
private[rss4s] object XmlDocument:
  /** Returns the root element of `s`, or `None` when `s` is not well-formed XML or refers to an external entity. */
  def load(s: String): Option[Elem] =
    Try(XML.withSAXParser(newParser()).loadString(s)).toOption

  // A DOCTYPE is allowed so that feeds declaring one can be read. Secure processing limits entity expansion, and
  // the empty access lists make any external entity reference fail instead of being fetched. The JDK's built-in
  // parser is used even when another SAX implementation is on the classpath, because these settings are specific to
  // it; another implementation could reject them and make every document fail to load.
  private def newParser(): SAXParser =
    val factory = SAXParserFactory.newDefaultInstance()
    factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
    factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
    factory.setNamespaceAware(false)
    factory.setXIncludeAware(false)
    val parser = factory.newSAXParser()
    parser.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "")
    parser.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "")
    parser
