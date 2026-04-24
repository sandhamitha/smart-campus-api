package com.smartcampus.store;

import com.smartcampus.model.Room;
import com.smartcampus.model.Sensor;
import com.smartcampus.model.SensorReading;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central in-memory store. ConcurrentHashMap is used to ensure thread-safety
 * under concurrent JAX-RS requests without requiring explicit synchronisation.
 */
public class DataStore {

    private static final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private static final Map<String, Sensor> sensors = new ConcurrentHashMap<>();
    private static final Map<String, List<SensorReading>> readings = new ConcurrentHashMap<>();

    static {
        // --- Sample Rooms ---
        Room r1 = new Room("LIB-301", "Library Quiet Study", 40);
        Room r2 = new Room("CS-101", "Computer Science Lab", 30);
        Room r3 = new Room("ENG-205", "Engineering Workshop", 20);
        rooms.put(r1.getId(), r1);
        rooms.put(r2.getId(), r2);
        rooms.put(r3.getId(), r3);

        // --- Sample Sensors ---
        Sensor s1 = new Sensor("TEMP-001", "Temperature", "ACTIVE", 22.5, "LIB-301");
        Sensor s2 = new Sensor("CO2-001", "CO2", "ACTIVE", 412.0, "CS-101");
        Sensor s3 = new Sensor("OCC-001", "Occupancy", "MAINTENANCE", 0.0, "CS-101");
        sensors.put(s1.getId(), s1);
        sensors.put(s2.getId(), s2);
        sensors.put(s3.getId(), s3);

        // Register sensor IDs against their rooms
        r1.getSensorIds().add(s1.getId());
        r2.getSensorIds().add(s2.getId());
        r2.getSensorIds().add(s3.getId());

        // Initialise empty reading lists
        readings.put(s1.getId(), new ArrayList<>());
        readings.put(s2.getId(), new ArrayList<>());
        readings.put(s3.getId(), new ArrayList<>());
    }

    // --- Room operations ---

    public static Map<String, Room> getRooms() { return rooms; }

    public static Room getRoom(String id) { return rooms.get(id); }

    public static void putRoom(Room room) { rooms.put(room.getId(), room); }

    public static boolean removeRoom(String id) { return rooms.remove(id) != null; }

    // --- Sensor operations ---

    public static Map<String, Sensor> getSensors() { return sensors; }

    public static Sensor getSensor(String id) { return sensors.get(id); }

    public static void putSensor(Sensor sensor) {
        sensors.put(sensor.getId(), sensor);
        readings.putIfAbsent(sensor.getId(), new ArrayList<>());
    }

    public static boolean removeSensor(String id) { return sensors.remove(id) != null; }

    // --- Reading operations ---

    public static List<SensorReading> getReadings(String sensorId) {
        return readings.getOrDefault(sensorId, new ArrayList<>());
    }

    public static void addReading(String sensorId, SensorReading reading) {
        readings.computeIfAbsent(sensorId, k -> new ArrayList<>()).add(reading);
    }
}
