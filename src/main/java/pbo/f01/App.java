package pbo.f01;

// 12S24028 - Rotua Immanuela Tampubolon
import jakarta.persistence.*;
import java.util.List;
import java.util.Scanner;

public class App {

    public static void main(String[] args) {
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("parkit-pu");
        EntityManager em = emf.createEntityManager();
        Scanner scanner = new Scanner(System.in);

        try {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                if (line == null || line.trim().isEmpty()) continue;

                String[] parts = line.split("#", -1);
                String cmd = parts[0].trim();

                switch (cmd) {

                    case "area-add": {
                        if (parts.length < 4) break;
                        String name = parts[1];
                        int capacity;
                        try {
                            capacity = Integer.parseInt(parts[2].trim());
                        } catch (NumberFormatException e) {
                            break;
                        }
                        String allowedType = parts[3].trim();

                        // Check duplicate
                        long count = em.createQuery(
                                "SELECT COUNT(a) FROM ParkingArea a WHERE a.name = :name", Long.class)
                                .setParameter("name", name)
                                .getSingleResult();
                        if (count > 0) break;

                        em.getTransaction().begin();
                        ParkingArea area = new ParkingArea(name, capacity, allowedType);
                        em.persist(area);
                        em.getTransaction().commit();
                        break;
                    }

                    case "vehicle-add": {
                        if (parts.length < 4) break;
                        String plate = parts[1];
                        String owner = parts[2];
                        String type = parts[3].trim();

                        // Check duplicate
                        long count = em.createQuery(
                                "SELECT COUNT(v) FROM Vehicle v WHERE v.plateNumber = :plate", Long.class)
                                .setParameter("plate", plate)
                                .getSingleResult();
                        if (count > 0) break;

                        em.getTransaction().begin();
                        Vehicle vehicle = new Vehicle(plate, owner, type);
                        em.persist(vehicle);
                        em.getTransaction().commit();
                        break;
                    }

                    case "park": {
                        if (parts.length < 3) break;
                        String plate = parts[1];
                        String areaName = parts[2];

                        // Find vehicle
                        List<Vehicle> vehicles = em.createQuery(
                                "SELECT v FROM Vehicle v WHERE v.plateNumber = :plate", Vehicle.class)
                                .setParameter("plate", plate)
                                .getResultList();
                        if (vehicles.isEmpty()) break;
                        Vehicle vehicle = vehicles.get(0);

                        // Find area
                        List<ParkingArea> areas = em.createQuery(
                                "SELECT a FROM ParkingArea a WHERE a.name = :name", ParkingArea.class)
                                .setParameter("name", areaName)
                                .getResultList();
                        if (areas.isEmpty()) break;
                        ParkingArea area = areas.get(0);

                        // Validate: vehicle already parked
                        if (vehicle.getParkingArea() != null) break;

                        // Validate: type must match
                        if (!vehicle.getType().equals(area.getAllowedType())) break;

                        // Validate: capacity
                        long occupied = em.createQuery(
                                "SELECT COUNT(v) FROM Vehicle v WHERE v.parkingArea = :area", Long.class)
                                .setParameter("area", area)
                                .getSingleResult();
                        if (occupied >= area.getCapacity()) break;

                        em.getTransaction().begin();
                        vehicle.setParkingArea(area);
                        em.merge(vehicle);
                        em.getTransaction().commit();
                        break;
                    }

                    case "display-all": {
                        List<ParkingArea> areas = em.createQuery(
                                "SELECT a FROM ParkingArea a ORDER BY a.name ASC", ParkingArea.class)
                                .getResultList();

                        for (ParkingArea area : areas) {
                            List<Vehicle> parked = em.createQuery(
                                    "SELECT v FROM Vehicle v WHERE v.parkingArea = :area ORDER BY v.plateNumber ASC",
                                    Vehicle.class)
                                    .setParameter("area", area)
                                    .getResultList();

                            System.out.println(area.getName() + " " + area.getAllowedType() + " "
                                    + area.getCapacity() + "|" + parked.size());

                            for (Vehicle v : parked) {
                                System.out.println(v.getPlateNumber() + " " + v.getOwner() + " " + v.getType());
                            }
                        }
                        break;
                    }

                    default:
                        break;
                }
            }
        } finally {
            scanner.close();
            if (em.isOpen()) em.close();
            if (emf.isOpen()) emf.close();
        }
    }
}