package com.yourname.leetcodetracker.ui;

/**
 * Exists for one reason: when Java's launcher sees that the class you
 * told it to run (MainApp) directly extends javafx.application.Application,
 * it does an extra check for the JavaFX modules on the MODULE path
 * specifically -- and fails that check here, because this project has no
 * module-info.java and puts JavaFX on the plain classpath instead (via
 * Maven), which is a perfectly normal, supported way to use JavaFX; it's
 * just not what that particular launcher check is looking for.
 *
 * Launcher itself does NOT extend Application, so Java's launcher doesn't
 * run that check at all for THIS class. All it does is hand off to
 * MainApp.main() immediately -- by the time that runs, it's just an
 * ordinary method call, and Application.launch() works fine off the
 * classpath. Run Launcher (not MainApp) with the IDE's play button and the
 * "JavaFX runtime components are missing" error goes away.
 *
 * mvn javafx:run doesn't need this trick -- that plugin sets up the
 * module path correctly on its own. This class exists purely so the
 * ordinary play button also works.
 */
public class Launcher {
    public static void main(String[] args) {
        MainApp.main(args);
    }
}
