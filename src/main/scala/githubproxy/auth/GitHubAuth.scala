package githubproxy.auth

import io.circe.*
import io.circe.generic.semiauto.*
import io.circe.parser.*
import pdi.jwt.{JwtAlgorithm, JwtCirce, JwtClaim}
import org.typelevel.log4cats.Logger

import java.time.Instant
import scala.util.{Failure, Success, Try}

case class GitHubAppConfig(
  appId: String,
  privateKey: String,
  installationId: String
)

case class AccessTokenResponse(
  token: String,
  expires_at: String
)

object AccessTokenResponse:
  given Decoder[AccessTokenResponse] = deriveDecoder

class GitHubAuth(config: GitHubAppConfig):
  
  def generateJWT(): Try[String] =
    Try {
      val now = Instant.now()
      val expiration = now.plusSeconds(600) // 10 minutes
      
      val claim = JwtClaim(
        issuer = Some(config.appId),
        issuedAt = Some(now.getEpochSecond),
        expiration = Some(expiration.getEpochSecond)
      )
      
      JwtCirce.encode(claim, config.privateKey, JwtAlgorithm.RS256)
    }
  
  def getInstallationAccessToken(): Try[String] =
    for {
      jwt <- generateJWT()
      token <- requestInstallationToken(jwt)
    } yield token
  
  private def requestInstallationToken(jwt: String): Try[String] =
    // This would make an HTTP request to GitHub's API
    // For now, returning a placeholder
    Try("ghs_placeholder_installation_token")