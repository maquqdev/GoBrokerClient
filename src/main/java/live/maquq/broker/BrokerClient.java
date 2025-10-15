package live.maquq.broker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.module.kotlin.KotlinModule;
import live.maquq.broker.common.BrokerMessage;
import live.maquq.broker.common.Subscription;
import live.maquq.broker.manager.SubscriptionManager;
import okhttp3.*;
import okio.ByteString;
import org.jetbrains.annotations.NotNull;
import org.msgpack.jackson.dataformat.MessagePackFactory;

import java.io.Closeable;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * WebSocket-based message broker client that implements the IBrokerClient interface.
 * This client connects to a broker server using WebSocket protocol and supports
 * publishing messages to channels and subscribing to receive messages.
 * <p>
 * The client uses MessagePack for efficient serialization/deserialization of messages
 * and supports authentication during the connection handshake.
 * <p>
 * Example usage:
 * <pre>
 * BrokerClient client = new BrokerClient("ws://localhost:8080/ws", "myuser", "mypass");
 *
 * // Connect to broker
 * boolean connected = client.connect().get();
 * if (connected) {
 *     // Publish a message
 *     client.publish("chat", Map.of("message", "Hello World"));
 *
 *     // Subscribe to messages
 *     client.subscribe("chat", String.class, message -> {
 *         System.out.println("Received: " + message);
 *     });
 * }
 *
 * // Clean up
 * client.close();
 * </pre>
 */
public class BrokerClient implements IBrokerClient, Closeable {

    private static final Logger LOGGER = Logger.getLogger(BrokerClient.class.getName());

    private final String url;
    private final String username;
    private final String password;
    private final OkHttpClient httpClient;
    private final ExecutorService executorService;
    private final SubscriptionManager subscriptionManager;
    private final CompletableFuture<Boolean> authFuture;
    private final ObjectMapper msgpackMapper;
    private WebSocket webSocket;

    public BrokerClient(final String url, final String username, final String password) {
        this(url, username, password, new OkHttpClient());
    }

    public BrokerClient(final String url, final String username, final String password, final OkHttpClient httpClient) {
        this.url = url;
        this.username = username;
        this.password = password;
        this.httpClient = httpClient;
        this.executorService = Executors.newCachedThreadPool();
        this.subscriptionManager = new SubscriptionManager();
        this.authFuture = new CompletableFuture<>();
        this.msgpackMapper = new ObjectMapper(new MessagePackFactory())
                .registerModule(new KotlinModule.Builder().build());
    }

    @Override
    public CompletableFuture<Boolean> connect() {
        final Request request = new Request.Builder().url(this.url).build();
        this.webSocket = this.httpClient.newWebSocket(request, new BrokerWebSocketListener());

        final CompletableFuture<Boolean> result = new CompletableFuture<>();

        this.executorService.submit(() -> {
            try {
                final Boolean authResult = this.authFuture.get(5, TimeUnit.SECONDS);
                result.complete(authResult);
            } catch (final TimeoutException exception) {
                LOGGER.log(Level.WARNING, "Connection timeout - authentication did not complete within 5 seconds", exception);
                result.complete(false);
            } catch (final Exception exception) {
                LOGGER.log(Level.SEVERE, "Failed to connect to broker", exception);
                result.complete(false);
            }
        });

        return result;
    }

    @Override
    public void disconnect() {
        if (this.webSocket != null)
            this.webSocket.close(1000, "Client initiated disconnect.");

        this.executorService.shutdown();
    }

    /**
     * Closes the broker connection. This method is part of the Closeable interface
     * and is called automatically when using try-with-resources.
     * <p>
     * Example usage:
     * <pre>
     * try (BrokerClient client = new BrokerClient("ws://localhost:8080/ws", "user", "pass")) {
     *     client.connect().get();
     *     // ... use client ...
     * } // Connection automatically closed here
     * </pre>
     */
    @Override
    public void close() {
        this.disconnect();
    }

    @Override
    public void publish(final String channel, final Object payload) {
        final BrokerMessage message = new BrokerMessage("publish", channel, payload);
        this.send(message);
    }

    @Override
    public <T> void subscribe(final String channel, final Class<T> ofType, final Consumer<T> onMessage) {
        @SuppressWarnings("unchecked") final Consumer<Object> callback = (Consumer<Object>) onMessage;
        final Subscription subscription = new Subscription(channel, callback, ofType);
        this.subscriptionManager.add(subscription);
        final BrokerMessage message = new BrokerMessage("subscribe", channel, null);
        this.send(message);
    }

    private void send(final BrokerMessage message) {
        this.executorService.submit(() -> {
            try {
                final byte[] bytes = this.msgpackMapper.writeValueAsBytes(message);
                if (this.webSocket != null)
                    this.webSocket.send(ByteString.of(bytes));

            } catch (final Exception exception) {
                LOGGER.log(Level.SEVERE, "Error sending message to broker", exception);
            }
        });
    }

    private class BrokerWebSocketListener extends WebSocketListener {
        @Override
        public void onOpen(@NotNull final WebSocket webSocket, @NotNull final Response response) {
            final Map<String, String> authPayload = new HashMap<>();
            authPayload.put("username", username);
            authPayload.put("password", password);
            send(new BrokerMessage("auth", null, authPayload));
        }

        @Override
        public void onMessage(@NotNull final WebSocket webSocket, @NotNull final ByteString bytes) {
            executorService.submit(() -> {
                try {
                    final BrokerMessage message = msgpackMapper.readValue(bytes.toByteArray(), BrokerMessage.class);
                    handleMessage(message);
                } catch (final Exception exception) {
                    LOGGER.log(Level.SEVERE, "Error processing received message", exception);
                }
            });
        }

        @Override
        public void onFailure(@NotNull final WebSocket webSocket, @NotNull final Throwable throwable, final Response response) {
            LOGGER.log(Level.SEVERE, "WebSocket connection failed", throwable);
            authFuture.complete(false);
            executorService.shutdown();
        }
    }

    private void handleMessage(final BrokerMessage message) {
        switch (message.getType()) {
            case "auth_success":
                LOGGER.log(Level.INFO, "Authentication successful");
                this.authFuture.complete(true);
                break;
            case "auth_error":
                LOGGER.log(Level.WARNING, "Authentication failed");
                this.authFuture.complete(false);
                this.disconnect();
                break;
            case "publish":
                if (message.getChannel() != null) {
                    final String channel = message.getChannel();
                    this.subscriptionManager.findForChannel(channel).forEach(sub -> {
                        try {
                            final Object payload = message.getPayload();
                            if (sub.getExpectedType().isInstance(payload) || payload instanceof Map) {
                                final Object payloadObject = this.msgpackMapper.convertValue(payload, sub.getExpectedType());
                                sub.getCallback().accept(payloadObject);
                            }
                        } catch (final IllegalArgumentException exception) {
                            LOGGER.log(Level.WARNING, "Failed to convert message payload for channel: " + channel, exception);
                        }
                    });
                }
                break;
            default:
                LOGGER.log(Level.FINE, "Received unknown message type: " + message.getType());
                break;
        }
    }
}