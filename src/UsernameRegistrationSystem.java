import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class UsernameRegistrationSystem {

    // username -> userId
    private final ConcurrentHashMap<String, String> usernameMap;

    // username -> attempt count
    private final ConcurrentHashMap<String, AtomicInteger> attemptCount;

    // Max heap for most attempted usernames
    private final PriorityBlockingQueue<Map.Entry<String, AtomicInteger>> maxHeap;

    public UsernameRegistrationSystem() {
        usernameMap = new ConcurrentHashMap<>();
        attemptCount = new ConcurrentHashMap<>();

        maxHeap = new PriorityBlockingQueue<>(11, (a, b) ->
                Integer.compare(b.getValue().get(), a.getValue().get()));
    }

    // Check if username is available (O(1))
    public boolean checkAvailability(String username) {
        incrementAttempt(username);
        return !usernameMap.containsKey(username);
    }

    // Register username (thread-safe)
    public synchronized boolean registerUsername(String username, String userId) {
        if (usernameMap.containsKey(username)) {
            return false; // already taken
        }
        usernameMap.put(username, userId);
        return true;
    }

    // Suggest alternatives
    public List<String> suggestAlternatives(String username) {
        List<String> suggestions = new ArrayList<>();

        // Append numbers
        for (int i = 1; i <= 20 && suggestions.size() < 5; i++) {
            String suggestion = username + i;
            if (!usernameMap.containsKey(suggestion)) {
                suggestions.add(suggestion);
            }
        }

        // Replace underscore with dot
        if (suggestions.size() < 5 && username.contains("_")) {
            String modified = username.replace("_", ".");
            if (!usernameMap.containsKey(modified)) {
                suggestions.add(modified);
            }
        }

        // Remove underscore
        if (suggestions.size() < 5 && username.contains("_")) {
            String modified = username.replace("_", "");
            if (!usernameMap.containsKey(modified)) {
                suggestions.add(modified);
            }
        }

        return suggestions;
    }

    // Increment attempt counter
    private void incrementAttempt(String username) {
        attemptCount.putIfAbsent(username, new AtomicInteger(0));
        AtomicInteger count = attemptCount.get(username);
        count.incrementAndGet();

        // Update heap
        maxHeap.removeIf(entry -> entry.getKey().equals(username));
        maxHeap.offer(Map.entry(username, count));
    }

    // Get most attempted username
    public String getMostAttempted() {
        Map.Entry<String, AtomicInteger> entry = maxHeap.peek();
        if (entry == null) return null;
        return entry.getKey() + " (" + entry.getValue().get() + " attempts)";
    }

    // For testing
    public static void main(String[] args) {

        UsernameRegistrationSystem system = new UsernameRegistrationSystem();

        // Pre-register some usernames
        system.registerUsername("john_doe", "101");
        system.registerUsername("admin", "1");

        // Simulate availability checks
        System.out.println("john_doe available? " +
                system.checkAvailability("john_doe"));  // false

        System.out.println("jane_smith available? " +
                system.checkAvailability("jane_smith")); // true

        // Simulate attempts
        for (int i = 0; i < 10543; i++) {
            system.checkAvailability("admin");
        }

        // Suggestions
        System.out.println("Suggestions for john_doe: " +
                system.suggestAlternatives("john_doe"));

        // Most attempted
        System.out.println("Most attempted: " +
                system.getMostAttempted());
    }
}
