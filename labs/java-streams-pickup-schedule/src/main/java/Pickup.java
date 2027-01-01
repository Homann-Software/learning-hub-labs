import java.time.LocalTime;

public record Pickup(
    String id,
    LocalTime time,
    boolean confirmed
) {}
