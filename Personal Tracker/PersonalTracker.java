import java.awt.GraphicsEnvironment;
import java.util.Scanner;
import javax.swing.SwingUtilities;

public class PersonalTracker {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.println("Personal Tracker");
            System.out.println("1. Console application");
            System.out.println("2. Swing GUI");
            System.out.println("0. Exit");
            System.out.print("Choose an option: ");
            if (!scanner.hasNextLine()) {
                return;
            }

            String choice = scanner.nextLine().trim();
            if ("1".equals(choice)) {
                PersonalTrackerService service =
                        new PersonalTrackerService(new TrackerData());
                new PersonalTrackerConsole(service, scanner).run();
                return;
            } else if ("2".equals(choice)) {
                if (GraphicsEnvironment.isHeadless()) {
                    System.err.println("The Swing GUI requires a graphical desktop.");
                    return;
                }

                PersonalTrackerService service =
                        new PersonalTrackerService(new TrackerData());
                SwingUtilities.invokeLater(() ->
                        new PersonalTrackerFrame(service).setVisible(true));
                return;
            } else if ("0".equals(choice)) {
                return;
            }
            System.out.println("Enter 1, 2, or 0.");
        }
    }
}
