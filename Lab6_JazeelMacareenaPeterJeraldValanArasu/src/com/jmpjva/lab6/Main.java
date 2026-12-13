package com.jmpjva.lab6;

import java.util.Hashtable;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * @author jazeel
 * @since 2026-12-13
 * What this code does:
 * JavaFX Lotto Number Generator (Week 13 Lab).
 * The user enters a minimum, maximum and quantity of balls.
 * The input is checked, then a background Thread generates unique numbers with SecureRandom and saves them to MySQL. Completed runs are stored in a Hashtable and shown on screen. Only 5 runs are allowed per session.
 */

public class Main extends Application {

    private static final int MAX_RUNS = 5;
    private static final int LOWEST = 0;
    private static final int HIGHEST = 100;

    // key = run number, value = the numbers, e.g. "12, 20, 22, 23, 28, 42"
    private final Hashtable<Integer, String> runResults = new Hashtable<>();

    private int completedRuns = 0;

    private TextField txtMin;
    private TextField txtMax;
    private TextField txtQuantity;
    private Button btnGenerate;
    private Label lblLatest;
    private TextArea txtHistory;
    private TextArea txtStatus;

    @Override
    public void start(Stage primaryStage) {
        try {
            Label lblTitle = new Label("Lotto Number Generator");
            lblTitle.getStyleClass().add("title");

            txtMin = new TextField();
            txtMin.setPromptText("0 - 100");
            txtMax = new TextField();
            txtMax.setPromptText("0 - 100");
            txtQuantity = new TextField();
            txtQuantity.setPromptText("e.g. 6");

            GridPane form = new GridPane();
            form.setHgap(10);
            form.setVgap(10);
            form.add(new Label("Minimum Number:"), 0, 0);
            form.add(txtMin, 1, 0);
            form.add(new Label("Maximum Number:"), 0, 1);
            form.add(txtMax, 1, 1);
            form.add(new Label("Quantity of Balls:"), 0, 2);
            form.add(txtQuantity, 1, 2);

            btnGenerate = new Button("Generate Lotto Numbers");
            btnGenerate.setOnAction(e -> handleGenerate());

            lblLatest = new Label("No draw yet");
            lblLatest.getStyleClass().add("latest");
            lblLatest.setWrapText(true);

            txtHistory = new TextArea();
            txtHistory.setEditable(false);
            txtHistory.setPrefRowCount(5);

            txtStatus = new TextArea();
            txtStatus.setEditable(false);
            txtStatus.setPrefRowCount(3);
            txtStatus.setWrapText(true);
            txtStatus.setText("Enter your numbers and press Generate. Runs left: " + MAX_RUNS);

            VBox root = new VBox(10,
                    lblTitle,
                    form,
                    btnGenerate,
                    new Label("Latest Result:"), lblLatest,
                    new Label("Run History:"), txtHistory,
                    new Label("Status Message:"), txtStatus);
            root.setPadding(new Insets(20));
            root.setAlignment(Pos.TOP_LEFT);

            // BorderPane is the root, same as the JavaFX template
            BorderPane borderPane = new BorderPane();
            borderPane.setCenter(root);

            Scene scene = new Scene(borderPane, 450, 620);
            scene.getStylesheets().add(getClass().getResource("application.css").toExternalForm());

            primaryStage.setTitle("Lab 6 - Lotto Number Generator");
            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // runs on the JavaFX thread when the button is clicked
    private void handleGenerate() {
        // five-run limit
        if (completedRuns >= MAX_RUNS) {
            txtStatus.setText("Limit reached: you can only do " + MAX_RUNS
                    + " runs in one session. Restart the app to start a new session.");
            return;
        }

        // validation
        String error = validateInput();
        if (error != null) {
            txtStatus.setText("Invalid input: " + error);
            return;
        }

        int min = Integer.parseInt(txtMin.getText().trim());
        int max = Integer.parseInt(txtMax.getText().trim());
        int quantity = Integer.parseInt(txtQuantity.getText().trim());
        int runNumber = completedRuns + 1;

        // stop the user from starting a second run while this one is working
        btnGenerate.setDisable(true);
        txtStatus.setText("Run " + runNumber + ": generating numbers and saving to database...");

        // number generation + JDBC happen in a background thread
        Thread worker = new Thread(new LottoTask(min, max, quantity, runNumber, this));
        worker.setDaemon(true); // thread stops if the window is closed
        worker.start();
    }

    // returns an error message, or null if the input is OK
    private String validateInput() {
        String minText = txtMin.getText().trim();
        String maxText = txtMax.getText().trim();
        String qtyText = txtQuantity.getText().trim();

        if (minText.isEmpty() || maxText.isEmpty() || qtyText.isEmpty()) {
            return "All fields are required.";
        }

        int min, max, quantity;
        try {
            min = Integer.parseInt(minText);
            max = Integer.parseInt(maxText);
            quantity = Integer.parseInt(qtyText);
        } catch (NumberFormatException e) {
            return "Please enter whole numbers only.";
        }

        if (min < LOWEST || min > HIGHEST || max < LOWEST || max > HIGHEST) {
            return "Minimum and maximum must be between " + LOWEST + " and " + HIGHEST + ".";
        }
        if (min > max) {
            return "Minimum cannot be greater than maximum.";
        }
        if (quantity <= 0) {
            return "Quantity must be a positive number.";
        }
        int available = max - min + 1;
        if (quantity > available) {
            return "Quantity cannot be more than " + available
                    + " (the number of unique values from " + min + " to " + max + ").";
        }
        return null;
    }

    // called by LottoTask through Platform.runLater() after a successful save
    public void onDrawSaved(int runNumber, int dbId, String result) {
        completedRuns++; // only count the run after it is saved
        runResults.put(runNumber, result);

        lblLatest.setText(result);
        showHistory();

        int left = MAX_RUNS - completedRuns;
        txtStatus.setText("Run " + runNumber + " saved to database (run_id " + dbId + "). "
                + "Runs left: " + left);

        if (left == 0) {
            txtStatus.appendText("\nYou have used all " + MAX_RUNS + " runs for this session.");
        }
        btnGenerate.setDisable(false);
    }

    // called by LottoTask through Platform.runLater() if something failed
    public void onDrawFailed(String message) {
        txtStatus.setText(message);
        btnGenerate.setDisable(false);
    }

    // reads the run history back out of the Hashtable
    private void showHistory() {
        StringBuilder sb = new StringBuilder();
        // Hashtable has no order, so loop by run number to show 1, 2, 3...
        for (int run = 1; run <= runResults.size(); run++) {
            if (runResults.containsKey(run)) {
                sb.append("Run ").append(run).append(": ").append(runResults.get(run)).append("\n");
            }
        }
        txtHistory.setText(sb.toString());
    }

    public static void main(String[] args) {
        launch(args);
    }
}