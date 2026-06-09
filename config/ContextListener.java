package config;

import dao.RideDAO;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@WebListener
public class ContextListener implements ServletContextListener {

    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        System.out.println("[Scheduler] Starting Scheduled Rides Scheduler Background Thread...");
        scheduler = Executors.newSingleThreadScheduledExecutor();
        
        Runnable scanTask = new ScanTask();

        // Scan the database every 10 seconds, starting immediately
        scheduler.scheduleAtFixedRate(scanTask, 0, 10, TimeUnit.SECONDS);
    }

    private static class ScanTask implements Runnable {
        @Override
        public void run() {
            try (Connection conn = DBConnection.getConnection()) {
                RideDAO rideDAO = new RideDAO();
                int activated = rideDAO.activateDueRides(conn);
                if (activated > 0) {
                    System.out.println("[Scheduler] Activated " + activated + " scheduled ride(s) to PENDING.");
                }
            } catch (SQLException e) {
                System.err.println("[Scheduler Error] Error checking scheduled rides: " + e.getMessage());
            }
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        System.out.println("[Scheduler] Stopping Scheduled Rides Scheduler Background Thread...");
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(3, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
            }
        }
    }
}
