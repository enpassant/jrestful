package io.github.enpassant.jrestful.example.starter;

import io.github.enpassant.jrestful.example.account.server.AccountManager;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.HttpException;

import java.text.MessageFormat;
import java.util.logging.Logger;

public class MainVerticle extends AbstractVerticle {
  private static final Logger LOGGER = Logger.getLogger(MainVerticle.class.getName());

  @Override
  public void start(final Promise<Void> startPromise) {
    final int defaultInstances = Math.min(8, Runtime.getRuntime().availableProcessors());
    final int instances = config().getInteger("serverInstances", defaultInstances);
    final Future<String> futureOTP = deployServer(8000, instances);
    final Future<String> futureCIB = deployServer(8100, instances);

    Future.all(futureOTP, futureCIB).compose(compositeFuture -> {
      final WebClientVerticle webClientVerticle = new WebClientVerticle();
      return vertx.deployVerticle(webClientVerticle);
    }).onComplete(result -> {
      if (result.succeeded()) {
        startPromise.complete();
      } else {
        startPromise.fail(result.cause());
      }
      if (!System.getProperty("shutdown.when.complete", "").isBlank()) {
        vertx.close();
      }
    });
  }

  private Future<String> deployServer(final int port, final int instances) {
    final AccountManager accountManager = new AccountManager();
    final DeploymentOptions options = new DeploymentOptions()
      .setConfig(new JsonObject().put("port", port))
      .setInstances(instances);
    return vertx.deployVerticle(() -> new RestServerVerticle(accountManager), options);
  }

  private void handleFailure(final RoutingContext routingContext) {
    final Throwable failure = routingContext.failure();
    if (failure instanceof final HttpException httpException) {
      LOGGER.info(() -> MessageFormat.format("Http failure: {0}", httpException.getMessage()));
      routingContext.response()
        .setStatusCode(httpException.getStatusCode())
        .end(httpException.getMessage());
    } else {
      LOGGER.severe(() -> MessageFormat.format("Failure: {0}", failure.getMessage()));
      throw new RuntimeException(failure);
    }
  }
}
