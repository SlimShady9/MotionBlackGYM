package com.epam.web;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.epam.TestApplicationContext;
import com.epam.config.AppConfig;
import com.epam.facade.GymFacade;
import com.epam.service.AuthenticationService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class GymControllerTest {

    private ConfigurableApplicationContext context;
    private LocalValidatorFactoryBean validator;
    private MockMvc mvc;
    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void setUp() {
        context = TestApplicationContext.start("local", AppConfig.class);
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        var facade = context.getBean(GymFacade.class);
        mvc = MockMvcBuilders.standaloneSetup(
            new AuthenticationController(facade), new TraineeController(facade),
            new TrainerController(facade), new TrainingController(facade))
            .setControllerAdvice(new ApiExceptionHandler()).setValidator(validator)
            .addFilters(new RequestFilter(context.getBean(AuthenticationService.class))).build();
    }

    @AfterEach
    void tearDown() {
        validator.close();
        context.close();
    }

    @Test
    void exercisesRestOperationsAndChangesWithoutRenamingUsers() throws Exception {
        var authUser = register("/api/trainees", """
            {"firstName":"Auth","lastName":"Rest"}
            """);
        var trainee = register("/api/trainees", """
            {"firstName":"Alice","lastName":"Rest"}
            """);
        var trainer = register("/api/trainers", """
            {"firstName":"Coach","lastName":"Rest","specialization":"YOGA"}
            """);
        var auth = basic(authUser);
        var traineeName = trainee.get("username").asString();
        var trainerName = trainer.get("username").asString();
        var traineePath = "/api/trainees/" + traineeName;
        var trainerPath = "/api/trainers/" + trainerName;

        assertEquals(200, getResult("/api/authentication", auth).getResponse().getStatus());
        assertEquals(401, getResult("/api/authentication", "Basic invalid").getResponse().getStatus());
        assertEquals(200, getResult("/api/training-types", auth).getResponse().getStatus());
        assertEquals(200, getResult(traineePath + "/available-trainers", auth).getResponse().getStatus());
        assertEquals(200, putResult(traineePath + "/trainers", auth,
            "{\"trainers\":[{\"username\":\"" + trainerName + "\"}]}").getResponse().getStatus());
        assertEquals(1, body(getResult(trainerPath, auth)).get("trainees").size());
        assertEquals(1, body(getResult(traineePath, auth)).get("trainers").size());
        var updated = body(putResult(traineePath, auth,
            "{\"firstName\":\"New\",\"lastName\":\"Name\",\"isActive\":true}"));
        assertEquals(traineeName, updated.get("username").asString());
        updated = body(putResult(trainerPath, auth,
            "{\"firstName\":\"New\",\"lastName\":\"Name\",\"isActive\":true}"));
        assertEquals(trainerName, updated.get("username").asString());
        assertEquals("YOGA", updated.get("specialization").asString());
        assertEquals(200, postResult("/api/trainings", auth, """
            {"traineeUsername":"%s","trainerUsername":"%s","trainingName":"Yoga",
             "trainingDate":"2026-01-01T10:00:00Z","trainingDuration":900000}
            """.formatted(traineeName, trainerName)).getResponse().getStatus());
        assertEquals(1, body(getResult(traineePath + "/trainings", auth)).size());
        assertEquals(1, body(getResult(trainerPath + "/trainings", auth)).get(0).get("traineeNames").size());
        assertEquals(200, patchResult(trainerPath + "/status", auth, "{\"isActive\":false}").getResponse().getStatus());
        assertEquals(409, patchResult(trainerPath + "/status", auth, "{\"isActive\":false}").getResponse().getStatus());
        assertEquals(200, putResult(traineePath + "/trainers", auth, "{\"trainers\":[]}").getResponse().getStatus());
        for (var candidate : body(getResult(traineePath + "/available-trainers", auth))) {
            assertNotEquals(trainerName, candidate.get("username").asString());
        }
        assertEquals(200, patchResult(traineePath + "/status", auth, "{\"isActive\":false}").getResponse().getStatus());
        var password = authUser.get("password").asString();
        assertEquals(200, putResult("/api/users/" + authUser.get("username").asString() + "/password", auth,
            "{\"oldPassword\":\"" + password + "\",\"newPassword\":\"newpassword\"}").getResponse().getStatus());
        var newAuth = basic(authUser.get("username").asString(), "newpassword");
        assertEquals(200, mvc.perform(delete(traineePath).header("Authorization", newAuth)).andReturn().getResponse().getStatus());
        assertEquals(404, getResult(traineePath, newAuth).getResponse().getStatus());
    }

    @Test
    void validatesInputsAndRejectsUnauthenticatedRequests() throws Exception {
        assertEquals(401, getResult("/api/training-types", null).getResponse().getStatus());
        var rejected = postResult("/api/trainees", null, "{\"firstName\":\"\",\"lastName\":\"Name\"}");
        assertEquals(400, rejected.getResponse().getStatus());
        assertNotNull(rejected.getResponse().getHeader("X-Transaction-Id"));
        var user = register("/api/trainees", "{\"firstName\":\"Alice\",\"lastName\":\"Valid\"}");
        var path = "/api/trainees/" + user.get("username").asString();
        assertEquals(400, patchResult(path + "/status", basic(user), "{}").getResponse().getStatus());
        assertEquals(200, putResult(path, basic(user),
            "{\"firstName\":\"Alice\",\"lastName\":\"Valid\",\"isActive\":false}").getResponse().getStatus());
        assertEquals(401, getResult("/api/authentication", basic(user)).getResponse().getStatus());
    }

    private JsonNode register(String path, String content) throws Exception {
        var result = postResult(path, null, content);
        assertEquals(201, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        return json.readTree(result.getResponse().getContentAsString());
    }

    private MvcResult getResult(String path, String auth) throws Exception {
        var request = get(path);
        if (auth != null) request.header("Authorization", auth);
        return mvc.perform(request).andReturn();
    }

    private MvcResult postResult(String path, String auth, String content) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON).content(content);
        if (auth != null) request.header("Authorization", auth);
        return mvc.perform(request).andReturn();
    }

    private MvcResult putResult(String path, String auth, String content) throws Exception {
        return mvc.perform(put(path).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
            .content(content)).andReturn();
    }

    private MvcResult patchResult(String path, String auth, String content) throws Exception {
        return mvc.perform(patch(path).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
            .content(content)).andReturn();
    }

    private JsonNode body(MvcResult result) throws Exception {
        assertEquals(200, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        return json.readTree(result.getResponse().getContentAsString());
    }

    private static String basic(JsonNode user) {
        return basic(user.get("username").asString(), user.get("password").asString());
    }

    private static String basic(String user, String password) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
    }
}
