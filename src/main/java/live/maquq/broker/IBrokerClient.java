package live.maquq.broker;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Interface for broker client operations.
 */
public interface IBrokerClient {

    /**
     * Connects to the broker server and performs authentication.
     * This method completes after receiving a response from the server.
     *
     * Example usage:
     * <pre>
     * BrokerClient client = new BrokerClient("ws://localhost:8080/ws", "username", "password");
     * boolean connected = client.connect().get();
     * if (connected) {
     *     System.out.println("Successfully connected to broker");
     * } else {
     *     System.out.println("Failed to connect");
     * }
     * </pre>
     *
     * @return CompletableFuture that completes with true if connection and authentication succeeded, false otherwise
     */
    CompletableFuture<Boolean> connect();

    /**
     * Closes the connection to the broker server.
     *
     * Example usage:
     * <pre>
     * BrokerClient client = new BrokerClient("ws://localhost:8080/ws", "username", "password");
     * client.connect().get();
     * // ... do some work ...
     * client.disconnect(); // Clean up connection
     * </pre>
     */
    void disconnect();

    /**
     * Publishes any object (payload) to the specified channel.
     * The payload will be serialized using MessagePack before sending.
     *
     * Example usage:
     * <pre>
     * class Message {
     *     String content;
     *     long timestamp;
     * }
     *
     * BrokerClient client = new BrokerClient("ws://localhost:8080/ws", "username", "password");
     * client.connect().get();
     *
     * Message message = new Message();
     * message.content = "Hello World";
     * message.timestamp = System.currentTimeMillis();
     * client.publish("chat", message);
     * </pre>
     *
     * @param channel The target channel name
     * @param payload The object to send, will be serialized
     */
    void publish(String channel, Object payload);

    /**
     * Subscribes to a channel, expecting messages of a specific type.
     * When a message is received on the channel, it will be deserialized to the specified type
     * and passed to the callback function.
     *
     * Example usage:
     * <pre>
     * class ChatMessage {
     *     String content;
     *     String sender;
     * }
     *
     * BrokerClient client = new BrokerClient("ws://localhost:8080/ws", "username", "password");
     * client.connect().get();
     *
     * client.subscribe("chat", ChatMessage.class, message -> {
     *     System.out.println("Received: " + message.content + " from " + message.sender);
     * });
     * </pre>
     *
     * @param <T> The type of object expected on the channel
     * @param channel The channel name to subscribe to
     * @param ofType The Class of the expected type
     * @param onMessage Consumer function executed when a valid message is received and deserialized
     */
    <T> void subscribe(String channel, Class<T> ofType, Consumer<T> onMessage);
}