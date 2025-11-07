package fractal;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Fractal program for rendering the Mandelbrot Set.
 *
 * @author SASMIT MISHRA
 */

public class Fractal extends Application {
    private final int WIDTH = 600;
    private final int HEIGHT = 600;
    private final int max_iteration = 1000;
    private final double ZOOM_FACTOR = 1.5;

    private double zoom = 1.0;
    private double offSet_X = 0.0;
    private double offSet_Y = 0.0;
    private boolean isThreaded = false;

    private Canvas canvas;
    private GraphicsContext gc;
    private PixelWriter pixelWriter;
    private TextField renderTimeField;
    private TextField zoomField;
    private TextField offsetXField;
    private TextField offsetYField;
    private TextField cursorXField;
    private TextField cursorYField;

    /**
     * Construct the GUI and register mouse events.
     *
     * @param stage the primary stage for this application
     * @throws Exception if there is a runtime error
     */
    @Override
    public void start(Stage stage) {
        BorderPane borderPane = new BorderPane();

        canvas = new Canvas(WIDTH, HEIGHT);
        gc = canvas.getGraphicsContext2D();
        pixelWriter = gc.getPixelWriter();
        canvas.setOnMouseClicked(this::handleMouseClick);

        FlowPane bottomPane = new FlowPane();
        bottomPane.setHgap(80);
        bottomPane.setAlignment(Pos.CENTER);

        Button resetButton = new Button("Reset Image");
        resetButton.setOnAction(e -> {
            resetFractal();
            renderFractal();
        });

        Button saveButton = new Button("Save Image");
        saveButton.setOnAction(e -> {saveImage(stage);});
        bottomPane.getChildren().addAll(resetButton, saveButton);

        FlowPane topPane = new FlowPane();
        topPane.setHgap(80);
        topPane.setAlignment(Pos.CENTER);

        CheckBox threadedCheckBox = new CheckBox("Threaded");
        threadedCheckBox.setOnAction(e -> {
            isThreaded = threadedCheckBox.isSelected();
            renderFractal();
        });

        GridPane gridPane = new GridPane();
        gridPane.setHgap(10);
        gridPane.setVgap(5);
        gridPane.setPadding(new Insets(5));

        renderTimeField = new TextField();
        renderTimeField.setEditable(false);

        zoomField = new TextField();
        zoomField.setEditable(false);

        offsetXField = new TextField();
        offsetXField.setEditable(false);

        offsetYField = new TextField();
        offsetYField.setEditable(false);

        cursorXField = new TextField();
        cursorXField.setEditable(false);

        cursorYField = new TextField();
        cursorYField.setEditable(false);

        gridPane.add(new Label("Render Time:"), 0, 0);
        gridPane.add(renderTimeField, 1, 0);
        gridPane.add(new Label("Zoom:"), 0, 1);
        gridPane.add(zoomField, 1, 1);
        gridPane.add(new Label("Offset X:"), 2, 0);
        gridPane.add(offsetXField, 3, 0);
        gridPane.add(new Label("Offset Y:"), 2, 1);
        gridPane.add(offsetYField, 3, 1);
        gridPane.add(new Label("Cursor X:"), 4, 0);
        gridPane.add(cursorXField, 5, 0);
        gridPane.add(new Label("Cursor Y:"), 4, 1);
        gridPane.add(cursorYField, 5, 1);

        topPane.getChildren().addAll(threadedCheckBox, gridPane);

        borderPane.setBottom(bottomPane);
        borderPane.setTop(topPane);
        borderPane.setCenter(canvas);

        canvas.setStyle("-fx-border-color: #888; -fx-border-width: 1px; -fx-background-color: white;");
        Scene scene = new Scene(borderPane);
        scene.getRoot().setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 13;");
        stage.setScene(scene);
        stage.setTitle("Fractal Zoomer");
        stage.show();

        renderFractal();
    }

    /**
     * Handles the mouse click events on the canvas.
     * Left click zooms in, right click zooms out.
     * Also updates the offset values based on the clicked coordinates
     * and triggers fractal re-rendering.
     *
     * @param event the MouseEvent triggered by user click
     */
    private void handleMouseClick(MouseEvent event) {
        if (event.getButton() == MouseButton.PRIMARY) {
            zoom *= ZOOM_FACTOR;
        } else if (event.getButton() == MouseButton.SECONDARY) {
            zoom /= ZOOM_FACTOR;
        }
        offSet_X += (event.getX() - WIDTH / 2.0) * 4.0 / (WIDTH * zoom);
        offSet_Y += (event.getY() - HEIGHT / 2.0) * 4.0 / (HEIGHT * zoom);

        Platform.runLater(() -> {
            cursorXField.setText(String.format("%.0f", event.getX()));
            cursorYField.setText(String.format("%.0f", event.getY()));
        });

        renderFractal();
    }

    /**
     * Renders the Fractal on the canvas.
     * Uses multithreading if enabled, otherwise renders sequentially.
     * Measures and updates the render time and other display info.
     */
    private void renderFractal() {
        long startTime = System.currentTimeMillis();

        if (isThreaded) {
            int numThreads = Runtime.getRuntime().availableProcessors();
            Thread[] threads = new Thread[numThreads];

            WritableImage image = new WritableImage(WIDTH, HEIGHT);
            PixelWriter writer = image.getPixelWriter();

            for (int i = 0; i < numThreads; i++) {
                int startX = i * (WIDTH / numThreads);
                int endX = (i == numThreads - 1) ? WIDTH : startX + (WIDTH / numThreads);

                threads[i] = new Thread(new Runnable() {
                    @Override
                    public void run() {
                        for (int x = startX; x < endX; x++) {
                            for (int y = 0; y < HEIGHT; y++) {
                                int color = makeCanvas(x, y);
                                writer.setArgb(x, y, color);
                            }
                        }
                    }
                });
                threads[i].start();
            }
            Thread waitThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    for (int i = 0; i < numThreads; i++) {
                        try {
                            threads[i].join();
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                    }

                    long renderTime = System.currentTimeMillis() - startTime;

                    Platform.runLater(new Runnable() {
                        @Override
                        public void run() {
                            gc.drawImage(image, 0, 0);
                            updateText(renderTime);
                        }
                    });
                }
            });
            waitThread.start();

        } else {
            for (int x = 0; x < WIDTH; x++) {
                for (int y = 0; y < HEIGHT; y++) {
                    int color = makeCanvas(x, y);
                    pixelWriter.setArgb(x, y, color);
                }
            }
            long renderTime = System.currentTimeMillis() - startTime;
            updateText(renderTime);
        }

    }

    /**
     * Calculates the color for a specific pixel based on the Fractal set algorithm.
     *
     * @param px the x-coordinate of the pixel
     * @param py the y-coordinate of the pixel
     * @return the ARGB color to be drawn at the pixel
     */
    private int makeCanvas(int px, int py) {
        double zx = 0;
        double zy = 0;
        double cx = (px - WIDTH / 2.0) * 4.0 / (WIDTH * zoom) + offSet_X;
        double cy = (py - HEIGHT / 2.0) * 4.0 / (HEIGHT * zoom) + offSet_Y;
        int iteration = 0;

        while (zx * zx + zy * zy < 4 && iteration < max_iteration) {
            double tmp = zx * zx - zy * zy + cx;
            zy = 2.0 * zx * zy + cy;
            zx = tmp;
            iteration++;
        }
        if (iteration == max_iteration) {
            return 0xFF000000;
        } else {
            return getColor(iteration);
        }
    }

    /**
     * Converts the iteration count into a color value using a gradient.
     *
     * @param iteration the number of iterations before divergence
     * @return an ARGB color value based on the iteration
     */
    private int getColor(int iteration) {
        double t = (double) iteration / max_iteration;
        int r = (int)(9 * (1 - t) * t * t * t * 255);
        int g = (int)(15 * (1 - t) * (1 - t) * t * t * 255);
        int b = (int)(8.5 * (1 - t) * (1 - t) * (1 - t) * t * 255);
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    /**
     * Resets the zoom and offset values to the default view.
     */
    private void resetFractal() {
        zoom = 1.0;
        offSet_X = 0.0;
        offSet_Y = 0.0;
    }

    /**
     * Updates the UI fields with the current render time, zoom, and offset values.
     *
     * @param renderTime the time taken to render the fractal in milliseconds
     */
    private void updateText(long renderTime) {
        renderTimeField.setText(renderTime + " ms");
        zoomField.setText(String.format("%.2fx", zoom));
        offsetXField.setText(String.format("%.4f", offSet_X));
        offsetYField.setText(String.format("%.4f", offSet_Y));
    }

    /**
     * Saves the current canvas image as a PNG file using a file chooser dialog.
     *
     * @param stage the current stage used for showing the file chooser
     */
    private void saveImage(Stage stage){
        WritableImage screenshot = canvas.snapshot(null, null);
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Image");
        FileChooser.ExtensionFilter extFilter = new FileChooser.ExtensionFilter("PNG", "*.png");
        fileChooser.getExtensionFilters().add(extFilter);
        File fileToSave = fileChooser.showSaveDialog(stage);
        if (fileToSave != null) {
            try {
                BufferedImage bufferedImage = SwingFXUtils.fromFXImage(screenshot, null);
                ImageIO.write(bufferedImage, "png", fileToSave);

            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * The main method launches the JavaFX application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }
}