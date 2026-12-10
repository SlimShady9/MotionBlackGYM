package com.epam;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.equalTo;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import com.epam.dao.TrainingDao;
import com.epam.domain.Training;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.service.TrainingService;

import io.micrometer.core.instrument.MeterRegistry;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
class RestHttpTest {

    @LocalServerPort
    private int port;
    @Autowired
    private MeterRegistry registry;
    @Autowired
    private TrainingDao trainingDao;
    @Autowired
    private TrainingService trainingService;

    @Test
    void recordsOperationsForControllersServicesAndDaos() {
        var daoSuccess = count("dao", "TrainingDaoInMem", "getAll", "success");
        var daoFailure = count("dao", "TrainingDaoInMem", "update", "failure");
        trainingDao.getAll();
        assertThrows(EntityNotFoundException.class, () -> trainingDao.update(new Training()));
        assertEquals(daoSuccess + 1, count("dao", "TrainingDaoInMem", "getAll", "success"));
        assertEquals(daoFailure + 1, count("dao", "TrainingDaoInMem", "update", "failure"));

        var serviceSuccess = count("service", "TrainingService", "getAllTrainings", "success");
        var serviceFailure = count("service", "TrainingService", "getTraining", "failure");
        trainingService.getAllTrainings();
        assertThrows(IllegalArgumentException.class, () -> trainingService.getTraining(null));
        assertEquals(serviceSuccess + 1, count("service", "TrainingService", "getAllTrainings", "success"));
        assertEquals(serviceFailure + 1, count("service", "TrainingService", "getTraining", "failure"));

        var controllerSuccess = count("controller", "TraineeController", "registerTrainee", "success");
        var registered = given().port(port).contentType("application/json")
            .body("{\"firstName\":\"Metric\",\"lastName\":\"Client\"}")
            .post("/api/trainees").then().statusCode(201).extract();
        assertEquals(controllerSuccess + 1, count("controller", "TraineeController", "registerTrainee", "success"));

        var controllerFailure = count("controller", "TraineeController", "getTrainee", "failure");
        given().port(port).auth().preemptive().basic(registered.path("username"), registered.path("password"))
            .get("/api/trainees/unknown.metric.user").then().statusCode(404);
        assertEquals(controllerFailure + 1, count("controller", "TraineeController", "getTrainee", "failure"));

        var trainerSuccess = count("controller", "TrainerController", "registerTrainer", "success");
        given().port(port).contentType("application/json")
            .body("{\"firstName\":\"Metric\",\"lastName\":\"Trainer\",\"specialization\":\"YOGA\"}")
            .post("/api/trainers").then().statusCode(201);
        assertEquals(trainerSuccess + 1, count("controller", "TrainerController", "registerTrainer", "success"));

        var authenticationSuccess = count("controller", "AuthenticationController", "login", "success");
        given().port(port).auth().preemptive().basic(registered.path("username"), registered.path("password"))
            .get("/api/authentication").then().statusCode(200);
        assertEquals(authenticationSuccess + 1, count("controller", "AuthenticationController", "login", "success"));

        var trainingSuccess = count("controller", "TrainingController", "trainingTypes", "success");
        given().port(port).auth().preemptive().basic(registered.path("username"), registered.path("password"))
            .get("/api/training-types").then().statusCode(200);
        assertEquals(trainingSuccess + 1, count("controller", "TrainingController", "trainingTypes", "success"));

        given().port(port).get("/actuator/prometheus").then().statusCode(200)
            .body(containsString("gym_operations_total"));
    }

    private double count(String layer, String component, String operation, String result) {
        var counter = registry.find("gym.operations").tags("layer", layer, "component", component,
            "operation", operation, "result", result).counter();
        return counter == null ? 0 : counter.count();
    }

    @Test
    void startsServletAndServesAuthenticatedRequestsAndOpenApi() {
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
            .body("username", equalTo(username));

        given().port(port).auth().preemptive().basic(username, password)
            .get("/api/docs/openapi.yaml").then().statusCode(200)
            .body(containsString("openapi: 3.0.3"));

        given().port(port).get("/actuator/beans").then().statusCode(200)
            .body("contexts", notNullValue())
            .body(containsString("authenticationService"));
    }
}
