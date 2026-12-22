package org.artec.editor.diagram;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/** Vérifie que les icônes palette TaskEvent sont bien embarquées dans le bundle listener. */
public final class ArcTaskEventPaletteResourcesCharacterization {

    private static final String ICON_BASE =
            "clipboard_organization_list_planning_task_event_icon_265393";
    private static int checks;

    private ArcTaskEventPaletteResourcesCharacterization() {
    }

    public static void main(String[] args) throws Exception {
        for (int size : new int[] { 32, 64 }) {
            Path path = Path.of("img", ICON_BASE + "." + size + ".png");
            check(Files.isRegularFile(path), "Ressource palette absente du bundle listener : " + path);
            try (InputStream input = Files.newInputStream(path)) {
                BufferedImage image = ImageIO.read(input);
                check(image != null, "PNG illisible : " + path);
                check(image.getWidth() == size && image.getHeight() == size,
                        "Dimensions incorrectes pour " + path + " : " + image.getWidth() + "x" + image.getHeight());
            }
        }
        String buildProperties = Files.readString(Path.of("build.properties"));
        check(buildProperties.contains("img/"), "build.properties doit embarquer img/ dans le bundle");

        System.out.println("OK ArcTaskEventPaletteResources : " + checks + " checks");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
