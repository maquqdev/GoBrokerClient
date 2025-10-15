package live.maquq.broker.common;

import java.util.function.Consumer;

/**
 * Internal representation of a channel subscription.
 * Contains the channel name, callback function, and expected payload type for type-safe message handling.
 */
public class Subscription {
    private final String channel;
    private final Consumer<Object> callback;
    private final Class<?> expectedType;

    /**
     * Creates a new Subscription.
     *
     * @param channel The channel name this subscription is for
     * @param callback Function to call when a message is received on this channel
     * @param expectedType The Class type expected for the payload, used for deserialization
     */
    public Subscription(String channel, Consumer<Object> callback, Class<?> expectedType) {
        this.channel = channel;
        this.callback = callback;
        this.expectedType = expectedType;
    }

    public String getChannel() {
        return channel;
    }

    public Consumer<Object> getCallback() {
        return callback;
    }

    public Class<?> getExpectedType() {
        return expectedType;
    }
}