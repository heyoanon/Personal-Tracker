import java.awt.GraphicsEnvironment;
import java.io.IOException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class PersonalTracker {
    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("Personal Tracker requires a graphical desktop to run.");
            return;
        }

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                TrackerStorage storage = new TrackerStorage();
                try {
                    TrackerData data = storage.load();
                    PersonalTrackerService service = new PersonalTrackerService(data);
                    new PersonalTrackerFrame(service, storage).setVisible(true);
                } catch (IOException | ClassNotFoundException e) {
                    JOptionPane.showMessageDialog(
                            null,
                            "Could not load Personal Tracker data:\n" + e.getMessage(),
                            "Startup Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        });
    }
}
