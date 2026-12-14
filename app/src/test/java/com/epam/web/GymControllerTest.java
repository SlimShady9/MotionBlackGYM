package com.epam.web;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.epam.App;
import com.epam.dao.TraineeDao;
import com.nimbusds.jwt.SignedJWT;

import jakarta.servlet.Filter;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(classes = App.class, properties = {
    "security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
    "security.jwt.lifetime=PT2M",
    "security.cors.allowed-origins=http://localhost:3000, http://localhost:3001",
    "security.actuator.username=actuator-test",
    "security.actuator.password=actuator-test-password"
})
@ActiveProfiles("local")
class GymControllerTest {

    @Autowired
    private WebApplicationContext context;
    private MockMvc mvc;
    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilters((Filter) context.getBean("springSecurityFilterChain")).build();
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

        assertEquals(200, postResult("/api/login", null, json.writeValueAsString(authUser)).getResponse().getStatus());
        assertEquals(401, postResult("/api/login", null,
            "{\"username\":\"" + authUser.get("username").asString() + "\",\"password\":\"wrong\"}")
            .getResponse().getStatus());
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
        var user = register("/api/trainees", "{\"firstName\":\"Alice\",\"lastName\":\"Valid\"}");
        var path = "/api/trainees/" + user.get("username").asString();
        assertEquals(400, patchResult(path + "/status", basic(user), "{}").getResponse().getStatus());
        assertEquals(200, putResult(path, basic(user),
            "{\"firstName\":\"Alice\",\"lastName\":\"Valid\",\"isActive\":false}").getResponse().getStatus());
        assertEquals(401, postResult("/api/login", null, json.writeValueAsString(user)).getResponse().getStatus());
    }

    @Test
    void rejectsMissingLoginCredentials() throws Exception {
        assertEquals(400, postResult("/api/login", null, "{}").getResponse().getStatus());
        assertEquals(400, postResult("/api/login", null,
            "{\"username\":\" \",\"password\":\"password\"}").getResponse().getStatus());
        assertEquals(400, postResult("/api/login", null,
            "{\"username\":\"user\",\"password\":\" \"}").getResponse().getStatus());
    }

    @Test
    void appliesCorsToPreflightAndAuthenticatedRequests() throws Exception {
        var allowedOrigin = "http://localhost:3000";
        var preflight = mvc.perform(options("/api/training-types")
            .header("Origin", allowedOrigin)
            .header("Access-Control-Request-Method", "GET")
            .header("Access-Control-Request-Headers", "authorization,content-type"))
            .andReturn().getResponse();
        assertEquals(200, preflight.getStatus());
        assertEquals(allowedOrigin, preflight.getHeader("Access-Control-Allow-Origin"));
        assertTrue(preflight.getHeader("Access-Control-Allow-Headers").contains("authorization"));
        assertNull(preflight.getHeader("Access-Control-Allow-Credentials"));

        var secondOrigin = mvc.perform(options("/api/training-types")
            .header("Origin", "http://localhost:3001")
            .header("Access-Control-Request-Method", "GET"))
            .andReturn().getResponse();
        assertEquals(200, secondOrigin.getStatus());
        assertEquals("http://localhost:3001", secondOrigin.getHeader("Access-Control-Allow-Origin"));

        assertEquals(403, mvc.perform(options("/api/training-types")
            .header("Origin", "http://untrusted.example")
            .header("Access-Control-Request-Method", "GET"))
            .andReturn().getResponse().getStatus());
        assertEquals(403, mvc.perform(options("/api/training-types")
            .header("Origin", allowedOrigin)
            .header("Access-Control-Request-Method", "TRACE"))
            .andReturn().getResponse().getStatus());
        assertEquals(403, mvc.perform(options("/api/training-types")
            .header("Origin", allowedOrigin)
            .header("Access-Control-Request-Method", "GET")
            .header("Access-Control-Request-Headers", "x-untrusted"))
            .andReturn().getResponse().getStatus());
        assertEquals(403, mvc.perform(get("/api/training-types").header("Origin", "http://untrusted.example"))
            .andReturn().getResponse().getStatus());

        var unauthenticated = mvc.perform(get("/api/training-types").header("Origin", allowedOrigin))
            .andReturn().getResponse();
        assertEquals(401, unauthenticated.getStatus());
        assertEquals(allowedOrigin, unauthenticated.getHeader("Access-Control-Allow-Origin"));

        var user = register("/api/trainees", "{\"firstName\":\"Cors\",\"lastName\":\"Test\"}");
        var authenticated = mvc.perform(get("/api/training-types").header("Origin", allowedOrigin)
            .header("Authorization", basic(user))).andReturn().getResponse();
        assertEquals(200, authenticated.getStatus());
        assertEquals(allowedOrigin, authenticated.getHeader("Access-Control-Allow-Origin"));

        var registration = mvc.perform(post("/api/trainees").header("Origin", allowedOrigin)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"firstName\":\"Cors\",\"lastName\":\"Location\"}")).andReturn().getResponse();
        assertEquals(201, registration.getStatus());
        assertEquals("Location", registration.getHeader("Access-Control-Expose-Headers"));
    }

    @Test
    void logoutRevokesOnlyTheCurrentToken() throws Exception {
        var user = register("/api/trainees", "{\"firstName\":\"Logout\",\"lastName\":\"Test\"}");
        var firstToken = basic(user);
        var secondToken = basic(user);

        assertEquals(401, postResult("/api/logout", null, "").getResponse().getStatus());
        assertEquals(204, postResult("/api/logout", firstToken, "").getResponse().getStatus());
        assertEquals(401, getResult("/api/training-types", firstToken).getResponse().getStatus());
        assertEquals(401, postResult("/api/logout", firstToken, "").getResponse().getStatus());
        assertEquals(200, getResult("/api/training-types", secondToken).getResponse().getStatus());
    }

    @Test
    void blocksLoginAfterThreeFailuresEvenWithCorrectPassword() throws Exception {
        var user = register("/api/trainees", "{\"firstName\":\"Locked\",\"lastName\":\"Login\"}");
        var wrong = json.writeValueAsString(java.util.Map.of(
            "username", user.get("username").asString(), "password", "wrong-password"));
        for (int attempt = 0; attempt < 3; attempt++) {
            assertEquals(401, postResult("/api/login", null, wrong).getResponse().getStatus());
        }
        var blocked = postResult("/api/login", null, json.writeValueAsString(user)).getResponse();
        assertEquals(401, blocked.getStatus());
        assertTrue(blocked.getContentAsString().contains("Invalid credentials"));
    }

    @Test
    void loginUsesConfiguredLifetimeAndUserIdAsSubject() throws Exception {
        var user = register("/api/trainees", "{\"firstName\":\"Lifetime\",\"lastName\":\"Test\"}");
        var beforeLogin = Instant.now();
        var response = postResult("/api/login", null, json.writeValueAsString(user)).getResponse();
        var afterLogin = Instant.now();
        assertEquals(200, response.getStatus());
        var claims = SignedJWT.parse(response.getContentAsString()).getJWTClaimsSet();
        var saved = context.getBean(TraineeDao.class).findByUsername(user.get("username").asString()).orElseThrow();
        assertEquals(saved.getUserId().toString(), claims.getSubject());
        assertTrue(claims.getExpirationTime().toInstant().isAfter(beforeLogin.plusSeconds(118)));
        assertTrue(!claims.getExpirationTime().toInstant().isAfter(afterLogin.plus(Duration.ofMinutes(2))));
    }

    @Test
    void passwordChangeUsesAuthenticatedIdAndRejectsOtherUsers() throws Exception {
        var owner = register("/api/trainees", "{\"firstName\":\"Owner\",\"lastName\":\"Password\"}");
        var other = register("/api/trainees", "{\"firstName\":\"Other\",\"lastName\":\"Password\"}");
        var ownerToken = basic(owner);
        var otherName = other.get("username").asString();
        var otherChange = json.writeValueAsString(java.util.Map.of(
            "oldPassword", other.get("password").asString(), "newPassword", "new-password"));
        assertEquals(403, putResult("/api/users/" + otherName + "/password", ownerToken, otherChange)
            .getResponse().getStatus());
        assertEquals(200, postResult("/api/login", null, json.writeValueAsString(other)).getResponse().getStatus());

        var ownerName = owner.get("username").asString();
        var ownerChange = json.writeValueAsString(java.util.Map.of(
            "oldPassword", owner.get("password").asString(), "newPassword", "new-password"));
        assertEquals(200, putResult("/api/users/" + ownerName + "/password", ownerToken, ownerChange)
            .getResponse().getStatus());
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

    private String basic(JsonNode user) throws Exception {
        return basic(user.get("username").asString(), user.get("password").asString());
    }

    private String basic(String user, String password) throws Exception {
        var credentials = json.writeValueAsString(java.util.Map.of("username", user, "password", password));
        var response = postResult("/api/login", null, credentials).getResponse();
        assertEquals(200, response.getStatus(), response.getContentAsString());
        return "Bearer " + response.getContentAsString();
    }
}
