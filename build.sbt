ThisBuild / scalaVersion := "3.9.0"

lazy val blocker = crossProject(JVMPlatform, NativePlatform)
  .in(file("."))
  .settings(
    name := "unbound-scheduled-blocker",
    libraryDependencies += "org.scalameta" %%% "munit" % "1.3.6" % Test
  )
  .jvmSettings(
    assembly / assemblyJarName := "unbound-scheduled-blocker.jar"
  )
  .nativeSettings(
    libraryDependencies += "io.github.cquiroz" %%% "scala-java-time" % "2.11.0",
    nativeConfig ~= { _.withBaseName("unbound-scheduled-blocker") }
  )
