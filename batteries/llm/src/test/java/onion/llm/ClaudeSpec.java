package onion.llm;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import onion.Defect;
import onion.Function0;
import onion.Result;
import onion.Shape;
import onion.Shapes;
import org.junit.Test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static onion.llm.FakeAnthropic.*;
import static org.junit.Assert.*;

public class ClaudeSpec {
    record Action(String owner, String task) {}
    record Summary(String title, List<Action> actions, Integer risk) {}

    // MappedShape identifies recursive records by the class of each build function.
    private static final Shape<Action> ACTION = Shapes.json(
        List.of("owner", "task"), List.of("String", "String"),
        l -> new Action((String) l.get(0), (String) l.get(1)), a -> List.of(a.owner(), a.task()));

    @SuppressWarnings("unchecked")
    private static final Shape<Summary> SUMMARY = Shapes.json(
        List.of("title", "actions", "risk"), List.of("String", "List[Nested]", "Int?"),
        Arrays.asList(null, (Function0<Object>) () -> ACTION, null),
        l -> new Summary((String) l.get(0), (List<Action>) l.get(1), (Integer) l.get(2)),
        s -> Arrays.asList(s.title(), s.actions(), s.risk()));

    private static final String ANSWER = """
        {"title":"Weekly sync","actions":[{"owner":"Sato","task":"design review"},{"owner":"Suzuki","task":"re-estimate"}],"risk":2}""";

    private static LlmError err(Result<?, LlmError> result) {
        assertTrue("expected an Err, got " + result, result.isErr());
        return result.getError();
    }

    @Test public void readsNestedRecordThroughShape() throws Exception {
        try (var fake = new FakeAnthropic(r -> message(ANSWER))) {
            var result = fake.client().ask(SUMMARY, "Summarize: notes");
            assertTrue(result.toString(), result.isOk());
            var s = result.get();
            assertEquals("Weekly sync", s.title());
            assertEquals(List.of("Sato", "Suzuki"), s.actions().stream().map(Action::owner).toList());
            assertEquals(Integer.valueOf(2), s.risk());
        }
    }

    @Test public void sendsModelEffortSchemaAndDefaultFallbacks() throws Exception {
        try (var fake = new FakeAnthropic(r -> message(ANSWER))) {
            fake.client().system("You summarize meetings.").ask(SUMMARY, "Summarize: notes");
            var req = fake.last();
            assertEquals("POST", req.method());
            assertTrue(req.uri().startsWith("/v1/messages"));
            assertEquals("test-key", req.headers().get("x-api-key"));
            assertTrue(Arrays.stream(req.headers().getOrDefault("anthropic-beta", "").split(","))
                .map(String::trim).anyMatch("server-side-fallback-2026-07-01"::equals));
            var json = req.json();
            assertEquals("claude-opus-5-5", json.path("model").asText());
            assertEquals(16000L, json.path("max_tokens").asLong());
            var output = json.path("output_config");
            assertEquals("medium", output.path("effort").asText());
            assertEquals("json_schema", output.path("format").path("type").asText());
            assertEquals(JSON.readTree(SUMMARY.jsonSchema()), output.path("format").path("schema"));
            assertTrue(json.path("fallbacks").isTextual());
            assertEquals("default", json.path("fallbacks").asText());
            assertFalse(json.has("thinking"));
            assertFalse(json.has("temperature"));
            assertTrue(json.path("system").toString().contains("You summarize meetings."));
            assertEquals("Summarize: notes", req.prompt());
        }
    }

    @Test public void invalidReportsAllPathsAndRawText() throws Exception {
        String bad = """
            {"title":"x","actions":[{"owner":"Sato","task":"a"},{"owner":7,"task":"b"}],"risk":"high"}""";
        try (var fake = new FakeAnthropic(r -> message(bad))) {
            var e = (LlmError.Invalid) err(fake.client().ask(SUMMARY, "p"));
            var paths = e.defects().stream().map(Defect::path).toList();
            assertTrue(paths.toString(), paths.contains("actions[1].owner"));
            assertTrue(paths.toString(), paths.contains("risk"));
            assertEquals(bad, e.rawText());
        }
    }

    @Test public void rejectsMissingSchemaBeforeSending() throws Exception {
        try (var fake = new FakeAnthropic(r -> message(ANSWER))) {
            Shape<String> shape = Shapes.regex("(.*)", List.of("s"), List.of("String"),
                l -> (String) l.get(0), null);
            var e = assertThrows(IllegalArgumentException.class, () -> fake.client().ask(shape, "p"));
            assertTrue(e.getMessage().contains("JSON Schema"));
            assertTrue(fake.requests().isEmpty());
        }
    }

    @Test public void refusalPrecedesEmptyContent() throws Exception {
        try (var fake = new FakeAnthropic(r -> refusal("cyber", "This request was declined."))) {
            var client = fake.client();
            var expected = new LlmError.Refusal("cyber", "This request was declined.");
            assertEquals(expected, err(client.ask(SUMMARY, "p")));
            assertEquals(expected, err(client.text("p")));
        }
    }

    @Test public void truncatedKeepsPartialText() throws Exception {
        String partial = "{\"title\":\"cut";
        try (var fake = new FakeAnthropic(r -> message(partial, "max_tokens"))) {
            assertEquals(new LlmError.Truncated("max_tokens", partial), err(fake.client().ask(SUMMARY, "p")));
        }
    }

    @Test public void badRequestIsSentOnce() throws Exception {
        try (var fake = new FakeAnthropic(r -> error(400, "invalid_request_error", "max_tokens: too large", false))) {
            assertEquals(new LlmError.Api(400, "invalid_request_error", "max_tokens: too large", false),
                err(fake.client().text("p")));
            assertEquals(1, fake.requests().size());
        }
    }

    @Test public void rateLimitIsRetryable() throws Exception {
        try (var fake = new FakeAnthropic(r -> error(429, "rate_limit_error", "slow down", false))) {
            assertEquals(new LlmError.Api(429, "rate_limit_error", "slow down", true), err(fake.client().text("p")));
        }
    }

    @Test public void serverErrorPreservesTwoSdkRetries() throws Exception {
        try (var fake = new FakeAnthropic(r -> error(500, "api_error", "internal", true))) {
            assertEquals(new LlmError.Api(500, "api_error", "internal", true), err(fake.client().text("p")));
            assertEquals(3, fake.requests().size());
        }
    }

    @Test public void refusedConnectionIsTransportError() throws Exception {
        var e = (LlmError.Transport) err(Llm.claude().baseUrl(deadUrl()).apiKey("test-key").text("p"));
        assertFalse(e.message().isEmpty());
        assertNotNull(e.cause());
    }

    @Test public void textSkipsThinkingAndOmitsFormat() throws Exception {
        try (var fake = new FakeAnthropic(r -> message("こんにちは"))) {
            assertEquals("こんにちは", fake.client().effort("low").text("Say hi in Japanese").get());
            var output = fake.last().json().path("output_config");
            assertEquals("low", output.path("effort").asText());
            assertFalse(output.has("format"));
        }
    }

    @Test public void builderIsImmutableAndValidatesImmediately() {
        var base = Llm.claude();
        var tuned = base.model("claude-sonnet-5-5").effort("HIGH").maxTokens(2000).fallbacks(false);
        assertEquals("claude-opus-5-5", base.model());
        assertEquals("medium", base.effort());
        assertEquals(16000, base.maxTokens());
        assertTrue(base.fallbacksEnabled());
        assertEquals("claude-sonnet-5-5", tuned.model());
        assertEquals("high", tuned.effort());
        assertEquals(2000, tuned.maxTokens());
        assertFalse(tuned.fallbacksEnabled());
        assertThrows(IllegalArgumentException.class, () -> base.effort("extreme"));
        assertThrows(IllegalArgumentException.class, () -> base.maxTokens(0));
        assertThrows(IllegalArgumentException.class, () -> base.baseUrl("localhost:8080"));
        assertThrows(IllegalArgumentException.class, () -> base.model(" "));
    }

    @Test public void disablingFallbacksRemovesFieldAndHeader() throws Exception {
        try (var fake = new FakeAnthropic(r -> message("ok"))) {
            fake.client().fallbacks(false).text("p");
            var req = fake.last();
            assertFalse(req.json().has("fallbacks"));
            assertFalse(req.headers().getOrDefault("anthropic-beta", "").contains("server-side-fallback"));
        }
    }

    @Test public void effectTableNamesOnlyPublicMethods() throws Exception {
        var effects = new HashMap<String, String>();
        try (var in = getClass().getClassLoader().getResourceAsStream("META-INF/onion/effect-table.txt")) {
            assertNotNull(in);
            var reader = new BufferedReader(new InputStreamReader(in, UTF_8));
            for (String line : reader.lines().map(String::trim).toList()) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                var entry = line.split("=", 2);
                var target = entry[0].split("#", 2);
                var cls = Class.forName(target[0]);
                if (!target[1].equals("*")) {
                    assertTrue(entry[0], Arrays.stream(cls.getMethods()).anyMatch(m -> m.getName().equals(target[1])));
                }
                effects.put(entry[0], entry[1]);
            }
        }
        for (String method : List.of("ask", "text")) {
            assertEquals("net:api.anthropic.com,env:ANTHROPIC_API_KEY", effects.get("onion.llm.Claude#" + method));
        }
        assertEquals("pure", effects.get("onion.llm.Claude#*"));
        assertEquals("pure", effects.get("onion.llm.LlmError#*"));
    }
}
