package onion.llm;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.util.List;
import java.util.stream.Collectors;
import onion.compiler.CompilerConfig;
import onion.compiler.OnionCompiler;
import onion.compiler.StreamInputSource;
import onion.tools.OnionShell;
import org.junit.Test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static onion.llm.FakeAnthropic.*;
import static org.junit.Assert.*;

public class OnionScriptSpec {
    private static Reply respond(Request request) {
        return switch (request.prompt()) {
            case "case:ok" -> message("""
                {"title":"Weekly sync","actions":[{"owner":"Sato","task":"design"},{"owner":"Suzuki","task":"estimate"}],"risk":2}""");
            case "case:invalid" -> message("""
                {"title":"x","actions":[{"owner":"Sato","task":"a"},{"owner":7,"task":"b"}]}""");
            case "case:refusal" -> refusal("cyber", "declined");
            case "case:truncated" -> message("{\"title\":", "max_tokens");
            case "case:api" -> error(400, "invalid_request_error", "bad request", false);
            default -> message("こんにちは");
        };
    }

    private static final String SCRIPT = """
        import { onion.llm.Llm; onion.llm.LlmError }
        record Action(owner: String, task: String) { shape doc = json }
        record Summary(title: String, actions: List[Action], risk: Int?) { shape doc = json }

        def show(r: Result[Summary, LlmError]): void {
          select r {
            case ok is Result.Ok:   println("ok: " + ok.value().title() + " / " + ok.value().actions()[1].owner() + " / " + ok.value().risk())
            case err is Result.Err:
              select err.error() {
                case e is LlmError.Refusal:   println("declined: " + e.category())
                case e is LlmError.Invalid:   foreach d: Defect in e.defects() { println("defect: " + d.path()) }
                case e is LlmError.Truncated: println("output cut at max_tokens")
                case e is LlmError.Api:       println("api " + e.status() + ": " + e.message())
                case e is LlmError.Transport: println("network")
              }
          }
        }

        val fake: String = System::getProperty("onion.llm.fake")
        val claude = Llm::claude().effort("low").system("You summarize meetings.").baseUrl(fake).apiKey("test-key")
        foreach c: String in ["ok", "invalid", "refusal", "truncated", "api"] {
          show(claude.ask(Summary::doc(), "case:" + c))
        }
        show(Llm::claude().baseUrl(System::getProperty("onion.llm.dead")).apiKey("test-key").ask(Summary::doc(), "case:ok"))
        val t: Result[String, LlmError] = claude.text("Say hi in Japanese")
        println("text: " + t.getOrElse("?"))
        println("schema-sent: " + Summary::doc().jsonSchema())
        """;

    private String runCapturing() {
        var shell = new OnionShell(getClass().getClassLoader(), List.of());
        var buffer = new ByteArrayOutputStream();
        var previous = System.out;
        try (var out = new PrintStream(buffer, true, UTF_8)) {
            System.setOut(out);
            var result = shell.run(SCRIPT, "LlmScript.on", new String[0]);
            out.flush();
            String output = buffer.toString(UTF_8);
            assertTrue(output, result.succeeded());
            return output;
        } finally {
            System.setOut(previous);
        }
    }

    @Test public void exhaustiveSelectHandlesEveryOutcome() throws Exception {
        String oldFake = System.getProperty("onion.llm.fake");
        String oldDead = System.getProperty("onion.llm.dead");
        try (var fake = new FakeAnthropic(OnionScriptSpec::respond)) {
            System.setProperty("onion.llm.fake", fake.url());
            System.setProperty("onion.llm.dead", deadUrl());
            String output = runCapturing();
            var lines = output.lines().toList();
            for (String expected : List.of("ok: Weekly sync / Suzuki / 2", "defect: actions[1].owner",
                    "declined: cyber", "output cut at max_tokens", "api 400: bad request", "network", "text: こんにちは")) {
                assertTrue(output, lines.contains(expected));
            }
            String prefix = "schema-sent: ";
            String schema = lines.stream().filter(l -> l.startsWith(prefix)).findFirst().orElseThrow().substring(prefix.length());
            var ask = fake.requests().stream().filter(r -> r.prompt().equals("case:ok")).findFirst().orElseThrow().json();
            assertEquals(JSON.readTree(schema), ask.path("output_config").path("format").path("schema"));
            assertEquals("low", ask.path("output_config").path("effort").asText());
            assertEquals("default", ask.path("fallbacks").asText());
        } finally {
            restore("onion.llm.fake", oldFake);
            restore("onion.llm.dead", oldDead);
        }
    }

    private static void restore(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }

    @Test public void missingTransportCaseReportsE0042() {
        String missing = SCRIPT.lines().filter(l -> !l.contains("LlmError.Transport")).collect(Collectors.joining("\n"));
        var compiler = new OnionCompiler(new CompilerConfig(List.of(), null, "UTF-8", "", 10));
        Thread thread = Thread.currentThread();
        var previous = thread.getContextClassLoader();
        try {
            thread.setContextClassLoader(getClass().getClassLoader());
            var result = compiler.compileDetailed(List.of(new StreamInputSource(() -> new StringReader(missing), "Missing.on")));
            assertTrue(result.hasErrors());
            var errors = result.diagnostics().allErrors();
            assertTrue(errors.toString(), errors.stream().anyMatch(e -> "E0042".equals(e.codeOrNull())));
        } finally {
            thread.setContextClassLoader(previous);
        }
    }
}
