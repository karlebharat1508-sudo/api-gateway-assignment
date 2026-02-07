package com.example.starter;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.CompositeFuture;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.client.WebClient;
import io.vertx.circuitbreaker.CircuitBreaker;
import io.vertx.circuitbreaker.CircuitBreakerOptions;

public class MainVerticle extends AbstractVerticle {

  private WebClient client;
  private CircuitBreaker circuitBreaker;

  @Override
  public void start(Promise<Void> startPromise) {

    Router router = Router.router(vertx);
    client = WebClient.create(vertx);

    circuitBreaker = CircuitBreaker.create(
      "api-circuit-breaker",
      vertx,
      new CircuitBreakerOptions()
        .setMaxFailures(3)
        .setTimeout(2000)
        .setResetTimeout(5000)
    );

    router.get("/aggregate").handler(this::handleAggregate);

    vertx.createHttpServer()
      .requestHandler(router)
      .listen(8080, http -> {
        if (http.succeeded()) {
          System.out.println("HTTP server started on port 8080");
          startPromise.complete();
        } else {
          startPromise.fail(http.cause());
        }
      });
  }


  // Request Handler
  private void handleAggregate(io.vertx.ext.web.RoutingContext ctx) {

    Future<JsonObject> postFuture = fetchPost();
    Future<JsonObject> userFuture = fetchUser();

    CompositeFuture.all(postFuture, userFuture)
      .onSuccess(ar -> {

        JsonObject response = new JsonObject()
          .put("post_title", postFuture.result().getString("title"))
          .put("author_name", userFuture.result().getString("name"));

        ctx.response()
          .putHeader("content-type", "application/json")
          .end(response.encode());
      })
      .onFailure(err -> sendError(ctx, err));
  }


  // External API Calls
  private Future<JsonObject> fetchPost() {
    return circuitBreaker.execute(cb ->
      client.getAbs("https://jsonplaceholder.typicode.com/posts/1")
        .send(ar -> {
          if (ar.succeeded()) {
            cb.complete(ar.result().bodyAsJsonObject());
          } else {
            cb.fail(ar.cause());
          }
        })
    );
  }

  private Future<JsonObject> fetchUser() {
    return circuitBreaker.execute(cb ->
      client.getAbs("https://jsonplaceholder.typicode.com/users/1")
        .send(ar -> {
          if (ar.succeeded()) {
            cb.complete(ar.result().bodyAsJsonObject());
          } else {
            cb.fail(ar.cause());
          }
        })
    );
  }

  // Error Handling
  private void sendError(io.vertx.ext.web.RoutingContext ctx, Throwable err) {

    JsonObject errorResponse = new JsonObject()
      .put("error", "Failed to fetch data")
      .put("message", err.getMessage());

    ctx.response()
      .setStatusCode(500)
      .putHeader("content-type", "application/json")
      .end(errorResponse.encode());
  }
}
