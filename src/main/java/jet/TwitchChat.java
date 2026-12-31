package jet;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletionStage;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Anonymous Twitch chat over a secure web socket (port 443, so firewalls allow it). */
public class TwitchChat implements WebSocket.Listener {
    public static final String URL = "wss://irc-ws.chat.twitch.tv:443";
    public static volatile String status = "Not connected";
    private static final Pattern MESSAGE = Pattern.compile("^(?:@\\S+ )?:([a-z0-9_]+)!\\S+ PRIVMSG #\\S+ :(.*)$");
    private static volatile TwitchChat current;

    private final String channel;
    private final BiConsumer<String, String> onMessage;
    private final StringBuilder buffer = new StringBuilder();
    private volatile WebSocket socket;

    private TwitchChat(String channel, BiConsumer<String, String> onMessage) {
        this.channel = channel;
        this.onMessage = onMessage;
    }

    public static String clean(String input) {
        String s = input.trim().toLowerCase().replaceAll("/+$", "");
        return s.substring(s.lastIndexOf('/') + 1).replace("@", "").replace("#", "");
    }

    public static void connect(String url, String input, BiConsumer<String, String> onMessage) {
        String channel = clean(input);
        TwitchChat old = current;
        current = null;
        if (old != null && old.socket != null) old.socket.abort();
        if (!channel.matches("[a-z0-9_]{3,25}")) {
            status = "Type your Twitch channel name";
            return;
        }
        TwitchChat chat = new TwitchChat(channel, onMessage);
        current = chat;
        status = "Connecting...";
        HttpClient.newHttpClient().newWebSocketBuilder().connectTimeout(Duration.ofSeconds(10))
                .buildAsync(URI.create(url), chat)
                .whenComplete((ws, error) -> {
                    if (error != null && current == chat) {
                        Throwable cause = error.getCause() != null ? error.getCause() : error;
                        status = "Failed: " + cause.getClass().getSimpleName();
                    }
                });
    }

    @Override
    public void onOpen(WebSocket ws) {
        socket = ws;
        // each command must finish sending before the next one starts
        ws.sendText("NICK justinfan" + (10000 + (int) (Math.random() * 80000)) + "\r\n", true)
                .thenCompose(w -> w.sendText("JOIN #" + channel + "\r\n", true));
        ws.request(1);
    }

    @Override
    public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
        buffer.append(data);
        int end;
        while ((end = buffer.indexOf("\n")) >= 0) {
            String line = buffer.substring(0, end).replace("\r", "");
            buffer.delete(0, end + 1);
            if (current != this) break;
            if (line.startsWith("PING")) ws.sendText("PONG :tmi.twitch.tv\r\n", true);
            else if (line.contains(" 366 ") || line.contains(" JOIN #" + channel)) status = "Connected to " + channel;
            else {
                Matcher m = MESSAGE.matcher(line);
                if (m.find()) onMessage.accept(m.group(1), m.group(2));
            }
        }
        ws.request(1);
        return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
        if (current == this) status = "Disconnected, press Connect";
        return null;
    }

    @Override
    public void onError(WebSocket ws, Throwable error) {
        if (current == this) status = "Connection lost, press Connect";
    }
}
