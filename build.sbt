enablePlugins(ScalaNativePlugin)

name         := "unbound-scheduled-blocker"
scalaVersion := "3.9.0"

libraryDependencies ++= Seq(
  "io.github.cquiroz" %%% "scala-java-time" % "2.11.0",
  "org.scalameta"     %%% "munit"           % "1.3.6" % Test
)

nativeConfig ~= { _.withBaseName("unbound-scheduled-blocker") }
