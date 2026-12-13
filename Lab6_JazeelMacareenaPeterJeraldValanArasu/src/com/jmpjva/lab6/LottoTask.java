package com.jmpjva.lab6;

import java.sql.SQLException;
import java.util.List;

import javafx.application.Platform;

/**
 * @author jazeel
 * @since 2026-12-13
 * What this code does:
 * A Runnable task that runs in a background Thread.
 * It generates the lotto numbers and saves them to the database, then sends the result back to the JavaFX screen using Platform.runLater().
 */

public class LottoTask implements Runnable {

    private final int min;
    private final int max;
    private final int quantity;
    private final int runNumber;
    private final Main app;

    public LottoTask(int min, int max, int quantity, int runNumber, Main app) {
        this.min = min;
        this.max = max;
        this.quantity = quantity;
        this.runNumber = runNumber;
        this.app = app;
    }

    @Override
    public void run() {
        try {
            // 1. generate the numbers (not on the JavaFX thread)
            LottoGenerator generator = new LottoGenerator();
            List<Integer> numbers = generator.generate(min, max, quantity);
            String result = LottoGenerator.format(numbers);

            // 2. save to the database (not on the JavaFX thread)
            int dbId = Database.saveDraw(min, max, quantity, result);

            // 3. update the screen on the JavaFX Application Thread
            Platform.runLater(() -> app.onDrawSaved(runNumber, dbId, result));

        } catch (SQLException e) {
            Platform.runLater(() -> app.onDrawFailed(
                    "Database error: " + e.getMessage()
                    + "\nCheck that MySQL is running and lotto_db exists. Run not counted."));
        } catch (Exception e) {
            Platform.runLater(() -> app.onDrawFailed(
                    "Something went wrong: " + e.getMessage() + "\nRun not counted."));
        }
    }
}
