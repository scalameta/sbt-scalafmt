scalaVersion := "2.12.21"
ThisBuild / scalafmtSbtOnLoad := "warn"

def onLoadLogs(base: File) = (base / "target").allPaths.get()
  .filter(f => f.getName == "out" && f.getPath.contains("scalafmtSbtCheckOnLoad"))
// transient: sbt 2 would cache these checks
@transient val clearOnLoadLog = taskKey[Unit]("")
clearOnLoadLog := IO.delete(onLoadLogs(baseDirectory.value))
@transient val checkOnLoadLog = taskKey[Unit]("")
checkOnLoadLog := {
  val warned = onLoadLogs(baseDirectory.value)
    .exists(IO.read(_).contains("are not formatted"))
  // sbt 2 caches the on-load check, so a later load does not warn
  assert(warned == (sbtBinaryVersion.value == "1.0"), s"warned: $warned")
}
