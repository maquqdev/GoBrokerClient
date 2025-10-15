package live.maquq.broker.common;

/**
 * Represents a message sent between the client and broker server.
 * This class encapsulates the message structure used for all broker communications,
 * including authentication, publishing, and subscribing.
 */
public class BrokerMessage {
    private String type;
    private String channel;
    private Object payload;

    // Required for Jackson deserialization
    public BrokerMessage() {
    }

    /**
     * Creates a new BrokerMessage.
     *
     * @param type The message type (e.g., "auth", "publish", "subscribe", "auth_success", "auth_error")
     * @param channel The target channel for publish/subscribe operations (null for auth messages)
     * @param payload The message payload containing data or authentication credentials
     */
    public BrokerMessage(String type, String channel, Object payload) {
        this.type = type;
        this.channel = channel;
        this.payload = payload;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public Object getPayload() {
        return payload;
    }

    public void setPayload(Object payload) {
        this.payload = payload;
    }
}