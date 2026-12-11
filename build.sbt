organization := "dev.capslock"
organizationName := "capslock.dev"
organizationHomepage := Some(uri("https://www.3qe.us"))
startYear := Some(2025)
homepage := Some(uri("https://github.com/windymelt/rss4s"))
licenses := List(License("BSD-2-Clause", uri("https://spdx.org/licenses/BSD-2-Clause.html")))
scmInfo := Some(
  ScmInfo(
    uri("https://github.com/windymelt/rss4s"),
    "scm:git:https://github.com/windymelt/rss4s.git",
  )
)
developers := List(
  Developer(
    id = "windymelt",
    name = "windymelt",
    email = "windymelt@capslock.dev",
    url = uri("https://www.3qe.us"),
  )
)
versionScheme := Some("early-semver")
// Scala 3.3 is the LTS line. A library built with it can be used from any later Scala 3 version, whereas one built
// with a newer version requires its users to be on that version or later.
scalaVersion := "3.3.9"

lazy val root = project
  .in(file("."))
  .settings(
    name := "rss4s",
    description := "RSS 1.0, RSS 2.0 and Atom feed parser for Scala 3",
    scalacOptions ++= Seq("-deprecation", "-Wunused:imports"),
    // parseFeed must never throw, but XmlDocument calls SAXParserFactory.newDefaultInstance, which Java 9 added, so
    // on Java 8 it would throw NoSuchMethodError. Targeting Java 11, the oldest LTS release that has the method,
    // makes Java 8 refuse to load the library at all instead.
    scalacOptions += "-release:11",
    libraryDependencies ++= Seq(
      "org.scala-lang.modules" %% "scala-xml" % "2.5.0",
      "org.scalatest" %% "scalatest" % "3.2.20" % Test,
    ),
  )
