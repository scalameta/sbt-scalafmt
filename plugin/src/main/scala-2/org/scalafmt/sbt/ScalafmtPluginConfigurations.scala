package org.scalafmt.sbt

import sbt.*

import scala.annotation.nowarn

object ScalafmtPluginConfigurations {
  val supported = Seq(Compile, Test, IntegrationTest: @nowarn("cat=deprecation"))
}
