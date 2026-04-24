package com.smartcampus;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.jackson.JacksonFeature;

import java.net.URI;

public class Main {

    public static final String BASE_URI = "http://0.0.0.0:8080/api/v1/";

    public static HttpServer startServer() {
        ResourceConfig config = new ResourceConfig()
                .packages("com.smartcampus")
                .register(JacksonFeature.class);

        return GrizzlyHttpServerFactory.createHttpServer(URI.create(BASE_URI), config);
    }

    public static void main(String[] args) {
        HttpServer server = startServer();
        System.out.println("Smart Campus API started.");
        System.out.println("Discovery endpoint: http://localhost:8080/api/v1/");
        System.out.println("Press ENTER to stop the server.");
        // Block until stdin receives input (works in both terminal and background modes)
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdownNow));
        try { Thread.currentThread().join(); } catch (InterruptedException ignored) {}
    }
}
