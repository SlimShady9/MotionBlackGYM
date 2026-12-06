package com.epam;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import com.epam.config.AppConfig;

class RestHttpTest {
    @TempDir
    Path tempDir;

    @Test
    void startsServletAndServesAuthenticatedRequestsAndOpenApi() throws Exception {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("in-memory");
            context.register(AppConfig.class);
            context.refresh();
            var server = App.createServer(context, 0, tempDir);
            try {
                server.start();
                int port = server.getConnector().getLocalPort();
                var registered = given().port(port).contentType("application/json")
                    .body("{\"firstName\":\"Http\",\"lastName\":\"Client\"}")
                    .post("/api/trainees").then().statusCode(201)
                    .header("X-Transaction-Id", notNullValue()).extract();
                var username = registered.path("username").toString();
                var password = registered.path("password").toString();
                given().port(port).get("/api/training-types").then().statusCode(401)
                    .header("WWW-Authenticate", containsString("Basic"));
                given().port(port).auth().preemptive().basic(username, password)
                    .get("/api/trainees/{username}", username).then().statusCode(200)
                    .body("username", org.hamcrest.Matchers.equalTo(username));
                given().port(port).auth().preemptive().basic(username, password)
                    .get("/api/docs/openapi.yaml").then().statusCode(200)
                    .body(containsString("openapi: 3.0.3"));
            } finally {
                server.stop();
                server.destroy();
            }
        }
    }
}
