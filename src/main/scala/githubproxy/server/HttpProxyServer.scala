package githubproxy.server

import cats.effect.*
import cats.syntax.all.*
import org.http4s.*
import org.http4s.dsl.Http4sDsl
import org.http4s.server.Server
import org.http4s.ember.server.EmberServerBuilder
import org.http4s.client.Client
import org.http4s.headers.{Authorization, `WWW-Authenticate`}
import org.http4s.Challenge
import org.typelevel.log4cats.Logger
import githubproxy.auth.{ClientAuth, GitHubAuth}
import com.comcast.ip4s.*
import cats.effect.*

class HttpProxyServer[F[_]: Async: Logger](
  client: Client[F],
  gitHubAuth: GitHubAuth,
  clientAuth: ClientAuth[F]
) extends Http4sDsl[F]:
  
  private val routes = HttpRoutes.of[F] {
    case req @ GET -> path if path.toString.contains(".git") =>
      handleGitRequest(req)
    
    case req @ POST -> path if path.toString.contains(".git") =>
      handleGitRequest(req)
    
    case _ =>
      NotFound("Not a git repository")
  }
  
  private def handleGitRequest(req: Request[F]): F[Response[F]] =
    req.headers.get[Authorization] match
      case Some(Authorization(Credentials.Token(_, token))) =>
        for {
          userOpt <- clientAuth.verifyGitHubToken(token)
          response <- userOpt match
            case Some(user) => 
              Logger[F].info(s"Authenticated user: ${user.login}") *>
              forwardToGitHub(req)
            case None =>
              Logger[F].warn("Failed to authenticate user") *>
              Unauthorized(`WWW-Authenticate`(Challenge("Bearer", "GitHub")))
        } yield response
      
      case _ =>
        Unauthorized(`WWW-Authenticate`(Challenge("Bearer", "GitHub")))
  
  private def forwardToGitHub(req: Request[F]): F[Response[F]] =
    gitHubAuth.getInstallationAccessToken() match
      case scala.util.Success(appToken) =>
        val githubUri = Uri.unsafeFromString("https://github.com").resolve(req.uri)
        val githubReq = req.withUri(githubUri)
          .putHeaders(Authorization(Credentials.Token(AuthScheme.Bearer, appToken)))
        
        client.run(githubReq).use(resp => resp.pure[F])
      
      case scala.util.Failure(error) =>
        Logger[F].error(s"Failed to get GitHub App token: ${error.getMessage}") *>
        InternalServerError("Proxy authentication failed")
  
  def start(port: Int): Resource[F, Server] =
    EmberServerBuilder
      .default[F]
      .withHost(ipv4"0.0.0.0")
      .withPort(Port.fromInt(port).getOrElse(port"8080"))
      .withHttpApp(routes.orNotFound)
      .build