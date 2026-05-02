package com.smartcampus.app;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.server.ResourceConfig;

import java.io.IOException;
import java.net.URI;

public class Main {
    // Base URI includes the @ApplicationPath prefix because Grizzly does not
    // auto-honor @ApplicationPath when bootstrapped via createHttpServer.
    public static final String BASE_URI = "http://localhost:8080/api/v1/";

    public static HttpServer startServer() {
        ResourceConfig config = new ResourceConfig().packages("com.smartcampus.resource",
                "com.smartcampus.exception", "com.smartcampus.filter");
        return GrizzlyHttpServerFactory.createHttpServer(URI.create(BASE_URI), config);
    }

    public static void main(String[] args) throws IOException {
        final HttpServer server = startServer();
        System.out.println("Smart Campus API started at " + BASE_URI);
        System.out.println("Try: curl " + BASE_URI + "rooms");
        System.out.println("Press Ctrl+C to stop the server.");
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdownNow));
        try { Thread.currentThread().join(); } catch (InterruptedException ignored) {}
    }
}
