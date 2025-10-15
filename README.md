# BrokerClient

A Kotlin WebSocket client library for the [GoBroker](https://github.com/maquqdev/GoBroker) message broker. This library provides a simple and type-safe API for publishing messages to channels and subscribing to receive messages using Kotlin's coroutine-based architecture.

## Features

- 🚀 **WebSocket-based communication** with automatic reconnection handling
- 📦 **MessagePack serialization** for efficient data transfer
- 🔒 **Authentication support** during connection handshake
- 🎯 **Type-safe subscriptions** using Kotlin generics
- ⚡ **Coroutine-based** asynchronous operations
- 🧪 **Comprehensive test coverage** with JUnit 5
- 📚 **Rich documentation** with inline examples

## Quick Start

### Add Dependency

Add the following to your `build.gradle.kts`:

```kotlin
repositories {
    maven("https://jitpack.io")
}

dependencies {
    implementation("live.maquq:BrokerClient:1.0")
}
```

### Basic Usage
```kotlin
import live.maquq.broker.BrokerClient
import kotlinx.coroutines.runBlocking

// Define your message data class
data class ChatMessage(val content: String, val sender: String, val timestamp: Long)

fun main() = runBlocking {
    // Create client instance
    val client = BrokerClient("ws://localhost:8080/ws", "username", "password")

    // Connect to broker
    val connected = client.connect()
    if (connected) {
        println("Connected to broker!")

        // Publish a message
        val message = ChatMessage("Hello World!", "user123", System.currentTimeMillis())
        client.publish("chat", message)

        // Subscribe to messages
        client.subscribe<ChatMessage>("chat") { receivedMessage ->
            println("Received: ${receivedMessage.content} from ${receivedMessage.sender}")
        }
    }

    // Clean up
    client.close()
}
```
Check out examples for more


## API Reference

### BrokerClient

The main client class for interacting with the broker.

```kotlin
class BrokerClient(
    url: String,           // WebSocket URL (e.g., "ws://localhost:8080/ws")
    username: String,      // Authentication username
    password: String,      // Authentication password
    httpClient: OkHttpClient = OkHttpClient() // Optional custom HTTP client
) : IBrokerClient, Closeable
```

#### Methods

- `suspend connect(): Boolean` - Connect to broker and authenticate
- `disconnect()` - Close connection
- `publish(channel: String, payload: Any)` - Publish message to channel
- `subscribe<T>(channel: String, onMessage: (T) -> Unit)` - Subscribe with type safety
- `close()` - Close connection (implements Closeable)

### IBrokerClient Interface

Core interface defining broker operations.

```kotlin
interface IBrokerClient {
    suspend fun connect(): Boolean
    fun disconnect()
    fun publish(channel: String, payload: Any)
    fun <T : Any> subscribe(channel: String, ofType: Class<T>, onMessage: (T) -> Unit)
}
```

## Examples

The repository includes two example applications demonstrating publisher and subscriber patterns:

### Publisher Example

Run the publisher example:
```bash
./gradlew :examples:publisher:run
```

This application connects to a broker and publishes messages to a "chat" channel every 2 seconds.

### Subscriber Example

Run the subscriber example:
```bash
./gradlew :examples:subscriber:run
```

This application connects to a broker and listens for messages on the "chat" channel, printing received messages.

## Running Examples

1. **Start a GoBroker server** on `ws://localhost:8080/ws`
2. **Run the subscriber** in one terminal: `./gradlew :examples:subscriber:run`
3. **Run the publisher** in another terminal: `./gradlew :examples:publisher:run`
4. **Observe messages** being published and received

## Testing

Run the test suite:
```bash
./gradlew test
```

The library includes comprehensive unit tests covering:
- Connection management
- Message publishing
- Subscription handling
- Error scenarios

## Broker Compatibility

This library is designed to work with [GoBroker](https://github.com/maquqdev/GoBroker), a high-performance WebSocket message broker written in Go. Make sure your broker server implements the expected protocol:

- WebSocket connection with authentication
- MessagePack-encoded messages
- Channel-based pub/sub messaging

## Message Format

Messages are automatically serialized/deserialized using MessagePack. The internal message format includes:

## Thread Safety

The BrokerClient is designed to be used from a single coroutine context. All operations are asynchronous and thread-safe within the coroutine framework.

## Error Handling

The library includes built-in error handling for:
- Connection failures
- Authentication errors
- Serialization/deserialization issues
- WebSocket communication errors

## Contributing

1. Fork the repository
2. Create a feature branch
3. Add tests for new functionality
4. Ensure all tests pass
5. Submit a pull request

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Related Projects

- **[GoBroker](https://github.com/maquqdev/GoBroker)** - The companion broker server this library connects to

By developer, for developers