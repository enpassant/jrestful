package io.github.enpassant.jrestful.example.quarkus.server;

import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.jwt.build.Jwt;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;

@QuarkusTest
class AccountServerTest {
  @Test
  void exposesTheRestApiAtTheEntryPoint() {
    given()
      .accept("application/RestAPI+json")
      .when().get("/")
      .then()
      .statusCode(200)
      .contentType("application/RestAPI+json")
      .body(containsString("listAccounts"));
  }

  @Test
  void requiresAuthenticationForAccountOperations() {
    given()
      .accept("application/List[Account]+json")
      .when().get("/account")
      .then()
      .statusCode(401);
  }

  @Test
  void acceptsBasicAuthenticationWithoutIssuingAResponseToken() {
    given()
      .auth().preemptive().basic("admin", "xxx")
      .accept("application/List[Account]+json")
      .when().get("/account")
      .then()
      .statusCode(200)
      .header("Authorization", nullValue());
  }

  @Test
  void acceptsExternalBearerTokensWithoutIssuingAResponseToken() {
    final String token = Jwt.issuer("jrestful-example").upn("admin").groups("user").sign();

    given()
      .header("Authorization", "Bearer " + token)
      .accept("application/List[Account]+json")
      .when().get("/account")
      .then()
      .statusCode(200)
      .header("Authorization", nullValue());
  }

  @Test
  void acceptsScalarValueObjectsInJson() {
    given()
      .auth().preemptive().basic("admin", "xxx")
      .contentType("application/Name+json")
      .accept("application/Account+json")
      .body("\"Teszt Elek\"")
      .when().put("/account/new?new=true&accountNumber=12345678-87654321")
      .then()
      .statusCode(201)
      .body("name", equalTo("Teszt Elek"))
      .body("accountNumber", equalTo("12345678-87654321"));
  }

  @Test
  void rejectsAdminOperationsForAUser() {
    given()
      .auth().preemptive().basic("user", "xxx")
      .accept("application/Account+json")
      .when().delete("/account?accountNumber=missing")
      .then()
      .statusCode(403);
  }
}
