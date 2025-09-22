package githubproxy.auth

import cats.effect.*
import cats.syntax.all.*
import org.http4s.*
import org.http4s.client.Client
import org.http4s.headers.Authorization
import org.http4s.circe.*
import org.http4s.circe.CirceEntityCodec.*
import org.http4s.syntax.literals.*
import io.circe.*
import io.circe.generic.semiauto.*
import org.typelevel.log4cats.Logger

case class GitHubUser(
  login: String,
  id: Long,
  email: Option[String]
)

object GitHubUser:
  given Decoder[GitHubUser] = deriveDecoder

class ClientAuth[F[_]: Async: Logger](client: Client[F]):
  
  def verifyGitHubToken(token: String): F[Option[GitHubUser]] =
    val request = Request[F](
      method = Method.GET,
      uri = uri"https://api.github.com/user",
      headers = Headers(Authorization(Credentials.Token(AuthScheme.Bearer, token)))
    )
    
    client.expect[GitHubUser](request)
      .map(Some(_))
      .handleErrorWith { error =>
        Logger[F].warn(s"Failed to verify GitHub token: ${error.getMessage}") *>
        Async[F].pure(None)
      }
  
  def extractTokenFromAuth(authHeader: String): Option[String] =
    authHeader match
      case s"Bearer $token" => Some(token)
      case s"token $token" => Some(token)
      case _ => None