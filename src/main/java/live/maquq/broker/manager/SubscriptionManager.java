package live.maquq.broker.manager;

import live.maquq.broker.common.Subscription;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Internal manager for handling message subscriptions.
 * This class maintains a thread-safe mapping of channels to their subscribed callbacks.
 * It supports multiple subscribers per channel and provides methods to add, find, and clear subscriptions.
 *
 * Note: This class is internal and not intended for direct use by library consumers.
 * Subscriptions are managed automatically through the BrokerClient's subscribe methods.
 */
public class SubscriptionManager {

    private final ConcurrentHashMap<String, List<Subscription>> subscriptions;

    public SubscriptionManager() {
        this.subscriptions = new ConcurrentHashMap<>();
    }

    /**
     * Adds a new subscription to the specified channel.
     * If the channel doesn't exist, a new list is created.
     * Multiple subscriptions to the same channel are supported.
     *
     * @param subscription The subscription to add
     */
    public void add(Subscription subscription) {
        this.subscriptions.computeIfAbsent(subscription.getChannel(), k -> new ArrayList<>()).add(subscription);
    }

    /**
     * Finds all subscriptions for a given channel.
     *
     * @param channel The channel name to search for
     * @return List of subscriptions for the channel, or empty list if none found
     */
    public List<Subscription> findForChannel(String channel) {
        List<Subscription> subs = this.subscriptions.get(channel);
        return subs != null ? subs : new ArrayList<>();
    }

    /**
     * Clears all subscriptions from all channels.
     * This is typically called when disconnecting or cleaning up resources.
     */
    public void clear() {
        this.subscriptions.clear();
    }
}