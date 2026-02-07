package com.example.starter;

import io.vertx.core.Vertx;
import io.vertx.ext.web.client.WebClient;
import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(VertxExtension.class)
public class MainVerticleTest {

  private Vertx vertx;
  private WebClient client;

  @BeforeEach
  void deployVerticle(Vertx vertx, VertxTestContext testContext) {
    this.vertx = vertx;
    this.client = WebClient.create(vertx);

    vertx.deployVerticle(new MainVerticle(),
      testContext.succeeding(id -> testContext.completeNow()));
  }

  @AfterEach
  void tearDown(VertxTestContext testContext) {
    vertx.close(testContext.succeeding(ar -> testContext.completeNow()));
  }

  //CASE 1: Endpoint returns HTTP 200
  @Test
  void testAggregateReturns200(VertxTestContext testContext) {

    client.get(8080, "localhost", "/aggregate")
      .send(ar -> {
        if (ar.succeeded()) {
          assertEquals(200, ar.result().statusCode());
          testContext.completeNow();
        } else {
          testContext.failNow(ar.cause());
        }
      });
  }

  //CASE 2: Response is JSON
  @Test
  void testAggregateReturnsJsonContentType(VertxTestContext testContext) {

    client.get(8080, "localhost", "/aggregate")
      .send(ar -> {
        if (ar.succeeded()) {
          assertEquals(
            "application/json",
            ar.result().getHeader("content-type")
          );
          testContext.completeNow();
        } else {
          testContext.failNow(ar.cause());
        }
      });
  }

  // CASE 3: Response contains required fields
  @Test
  void testAggregateResponseContainsFields(VertxTestContext testContext) {

    client.get(8080, "localhost", "/aggregate")
      .send(ar -> {
        if (ar.succeeded()) {

          String body = ar.result().bodyAsString();
          assertNotNull(body);
          assertTrue(body.contains("post_title"));
          assertTrue(body.contains("author_name"));

          testContext.completeNow();
        } else {
          testContext.failNow(ar.cause());
        }
      });
  }

  // CASE 4: POST method is not allowed
  @Test
  void testPostMethodNotAllowed(VertxTestContext testContext) {

    client.post(8080, "localhost", "/aggregate")
      .send(ar -> {
        if (ar.succeeded()) {
          assertEquals(405, ar.result().statusCode());
          testContext.completeNow();
        } else {
          testContext.failNow(ar.cause());
        }
      });
  }

  // CASE 5: Invalid URL returns 404
  @Test
  void testInvalidEndpointReturns404(VertxTestContext testContext) {

    client.get(8080, "localhost", "/invalid")
      .send(ar -> {
        if (ar.succeeded()) {
          assertEquals(404, ar.result().statusCode());
          testContext.completeNow();
        } else {
          testContext.failNow(ar.cause());
        }
      });
  }
}
