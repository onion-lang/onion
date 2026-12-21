package onion.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Function;

import static java.nio.charset.StandardCharsets.UTF_8;

/** Loopback-only Messages API fixture. Tests never contact api.anthropic.com. */
final class FakeAnthropic implements AutoCloseable {
    static final ObjectMapper JSON = new ObjectMapper();
    private final HttpServer server;
    private final ConcurrentLinkedQueue<Request> captured = new ConcurrentLinkedQueue<>();

    record Request(String method, String uri, Map<String, String> headers, String body) {
        JsonNode json() {
            try {
                return JSON.readTree(body);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        String prompt() {
            var content = json().path("messages").path(0).path("content");
            return content.isTextual() ? content.asText() : content.path(0).path("text").asText();
        }
    }

    record Reply(int status, String body, Map<String, String> headers) {}

    FakeAnthropic(Function<Request, Reply> respond) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                var headers = new HashMap<String, String>();
                exchange.getRequestHeaders().forEach((key, values) ->
                    headers.put(key.toLowerCase(Locale.ROOT), String.join(",", values)));
                var request = new Request(exchange.getRequestMethod(), exchange.getRequestURI().toString(),
                    Map.copyOf(headers), new String(exchange.getRequestBody().readAllBytes(), UTF_8));
                captured.add(request);
                var reply = respond.apply(request);
                byte[] bytes = reply.body().getBytes(UTF_8);
                exchange.getResponseHeaders().add("content-type", "application/json");
                exchange.getResponseHeaders().add("request-id", "req_fake");
                reply.headers().forEach(exchange.getResponseHeaders()::add);
                exchange.sendResponseHeaders(reply.status(), bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        server.start();
    }

    String url() { return "http://127.0.0.1:" + server.getAddress().getPort(); }
    Claude client() { return Llm.claude().baseUrl(url()).apiKey("test-key"); }
    List<Request> requests() { return List.copyOf(captured); }
    Request last() {
        var all = requests();
        return all.get(all.size() - 1);
    }

    @Override public void close() { server.stop(0); }

    static Reply message(String text) { return message(text, "end_turn"); }

    static Reply message(String text, String stop) {
        return new Reply(200, """
            {"id":"msg_fake","type":"message","role":"assistant","model":"claude-opus-5-5",
             "content":[{"type":"thinking","thinking":"","signature":"sig_fake"},{"type":"text","text":%s}],
             "stop_reason":%s,"stop_sequence":null,"usage":{"input_tokens":12,"output_tokens":34}}
            """.formatted(JSON.valueToTree(text), JSON.valueToTree(stop)), Map.of());
    }

    static Reply refusal(String category, String explanation) {
        return new Reply(200, """
            {"id":"msg_fake","type":"message","role":"assistant","model":"claude-opus-5-5",
             "content":[],"stop_reason":"refusal","stop_sequence":null,
             "stop_details":{"type":"refusal","category":%s,"explanation":%s},
             "usage":{"input_tokens":12,"output_tokens":0}}
            """.formatted(JSON.valueToTree(category), JSON.valueToTree(explanation)), Map.of());
    }

    static Reply error(int status, String type, String message, boolean retry) {
        return new Reply(status, """
            {"type":"error","error":{"type":%s,"message":%s},"request_id":"req_fake"}
            """.formatted(JSON.valueToTree(type), JSON.valueToTree(message)),
            retry ? Map.of("retry-after-ms", "1") : Map.of("x-should-retry", "false"));
    }

    static String deadUrl() throws IOException {
        try (var socket = new ServerSocket(0)) {
            return "http://127.0.0.1:" + socket.getLocalPort();
        }
    }
}
