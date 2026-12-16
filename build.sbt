ThisBuild / scalaVersion := "3.9.0"
// CI sets VERSION to the name of the release tag
ThisBuild / version := sys.env.getOrElse("VERSION", "v0.0.0-dev").stripPrefix("v")

lazy val blocker = crossProject(JVMPlatform, NativePlatform)
  .in(file("."))
  .enablePlugins(BuildInfoPlugin)
  .settings(
    name             := "unbound-scheduled-blocker",
    buildInfoKeys    := Seq[BuildInfoKey](name, version),
    buildInfoPackage := "blocker",
    libraryDependencies += "org.scalameta" %%% "munit" % "1.3.6" % Test
  )
  .jvmSettings(
    assembly / assemblyJarName := "unbound-scheduled-blocker.jar"
  )
  .nativeSettings(
    libraryDependencies += "io.github.cquiroz" %%% "scala-java-time" % "2.11.0",
    nativeConfig ~= { _.withBaseName("unbound-scheduled-blocker") }
  )
