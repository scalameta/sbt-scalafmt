import scala.util.Properties.isJavaAtLeast

val scalafmtVersion = "3.11.5"
val scala2 = "2.12.21"
val scala3 = "3.9.0"

addCommandAlias("test2", s"++$scala2 plugin/scripted")
addCommandAlias("test3", s"++$scala3 plugin/scripted")

inThisBuild(List(
  // version is set dynamically by sbt-dynver, but let's adjust it
  version := {
    val curVersion = version.value
    def dynVer(out: sbtdynver.GitDescribeOutput): String = {
      def tagVersion = out.ref.dropPrefix
      if (out.isCleanAfterTag) tagVersion
      else if (System.getenv("CI") == null) s"$tagVersion-next-SNAPSHOT" // modified for local builds
      else if (out.commitSuffix.distance == 0) tagVersion
      else if (sys.props.contains("backport.release")) tagVersion
      else curVersion
    }
    dynverGitDescribeOutput.value.mkVersion(dynVer, curVersion)
  },
  organization := "org.scalameta",
  homepage := Some(uri("https://github.com/scalameta/sbt-scalafmt")),
  licenses :=
    Seq("Apache-2.0" -> uri("http://www.apache.org/licenses/LICENSE-2.0")),
  developers := List(
    Developer(
      "poslegm",
      "Mikhail Chugunkov",
      "poslegm@gmail.com",
      uri("https://chugunkov.website/"),
    ),
    Developer(
      "olafurpg",
      "Ólafur Páll Geirsson",
      "olafurpg@gmail.com",
      uri("https://geirsson.com"),
    ),
    Developer(
      "tanishiking",
      "Rikito Taniguchi",
      "rikiriki1238@gmail.com",
      uri("https://github.com/tanishiking/"),
    ),
  ),
  scalaVersion := scala2,
  crossScalaVersions := Seq(scala2, scala3),
  packageDoc / publishArtifact := insideCI.value,
  packageSrc / publishArtifact := insideCI.value,
))
LocalRootProject / publish / skip := true

onLoadMessage :=
  s"Welcome to sbt-scalafmt ${version.value} (scalafmt $scalafmtVersion)"

def isScala3 = Def.setting(scalaBinaryVersion.value == "3")

def fatalWarnings(config: Configuration) = config / compile / scalacOptions ++=
  List("-deprecation", "-feature", "-Werror")

lazy val plugin = project.enablePlugins(SbtPlugin, ScriptedPlugin).settings(
  moduleName := "sbt-scalafmt",
  libraryDependencies ++= List(
    "com.googlecode.java-diff-utils" % "diffutils" % "1.3.0",
    "org.scalameta" %% "scalafmt-sysops" % scalafmtVersion,
    "org.scalameta" %% "scalafmt-dynamic-core" % scalafmtVersion,
  ),
  libraryDependencies ++= {
    // scaladoc reads lm-coursier's TASTy, which references the compile-time-only
    // @dataclass.data annotation; same workaround as in sbt's own build
    // (sbt/sbt, modules depending on lm-coursier), see
    // https://github.com/scala/scala3/issues/18487
    if (isScala3.value)
      List("net.hamnaberg" %% "dataclass-annotation" % "0.3.0" % Provided)
    else Nil
  },
  scriptedBufferLog := false,
  scriptedLaunchOpts += s"-Dplugin.version=${version.value}",
  // scripted runs java, not the sbt script, so its builds miss SBT_OPTS
  scriptedLaunchOpts ++=
    List("sbt.override.build.repos", "sbt.repository.config")
      .flatMap(k => sys.props.get(k).map(v => s"-D$k=$v")),
  // For compat reasons we have this in here to ensure we are testing against 1.2.8
  // We honestly probably don't need to, so if this ever causes issues, rip it out.
  pluginCrossBuild / sbtVersion := {
    if (!isScala3.value) "1.12.9"
    else if (!isJavaAtLeast("17")) sys.error("Scala 3 requires JDK 17+")
    else "2.1.0"
  },
  conflictWarning := {
    if (!isScala3.value) conflictWarning.value
    else ConflictWarning("warn", Level.Warn, failOnConflict = false)
  },
  scalacOptions += { if (isScala3.value) "-release:17" else "-release:8" },
  scalacOptions ++= { if (isScala3.value) Nil else List("-Xsource:3") },
  fatalWarnings(Compile),
  fatalWarnings(Test),
)

// For some reason, it doesn't work if this is defined in globalSettings in PublishPlugin.
inScope(Global)(Seq(
  PgpKeys.pgpPassphrase := sys.env.get("PGP_PASSPHRASE").map(_.toCharArray()),
))
