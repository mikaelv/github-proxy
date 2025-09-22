package githubproxy

import cats.effect.*
import org.http4s.ember.client.EmberClientBuilder
import org.typelevel.log4cats.slf4j.Slf4jLogger
import githubproxy.auth.{GitHubAuth, GitHubAppConfig, ClientAuth}
import githubproxy.server.HttpProxyServer
import com.typesafe.config.ConfigFactory

object Main extends IOApp:
  
  given logger: org.typelevel.log4cats.Logger[IO] = Slf4jLogger.getLogger[IO]
  
  override def run(args: List[String]): IO[ExitCode] =
    val config = ConfigFactory.load()
    
    val appConfig = GitHubAppConfig(
      appId = config.getString("github.app.id"),
      privateKey = config.getString("github.app.private-key"),
      installationId = config.getString("github.app.installation-id")
    )
    
    val gitHubAuth = new GitHubAuth(appConfig)
    
    EmberClientBuilder.default[IO].build.use { client =>
      val clientAuth = new ClientAuth[IO](client)
      val httpServer = new HttpProxyServer[IO](client, gitHubAuth, clientAuth)
      
      for {
        _ <- logger.info("Starting GitHub Proxy server...")
        _ <- httpServer.start(8080).use { server =>
          logger.info("HTTP server started on port 8080") *>
          IO.never
        }
      } yield ExitCode.Success
    }