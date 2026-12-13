package dev.freddy.trazo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static dev.freddy.trazo.GestureModel.line;
import static org.junit.jupiter.api.Assertions.*;

class GestureModelTest {
    final GestureModel model = new GestureModel();

    @Test void varyingSamplingSpeedAndScale() {
        var p = model.predict(line(20,80,20,80,21,80,80,80,310,80));
        assertEquals("Derecha",p.name());
        assertTrue(p.accepted());
    }

    @Test void directionMatters() {
        assertEquals("Izquierda",model.predict(line(60,0,0,0)).name());
    }

    @Test void rejectsAmbiguousLabels() {
        model.add("Otra",line(0,0,10,0));
        assertFalse(model.predict(line(50,0,60,0)).accepted());
    }

    @Test void survivesRestartAndUndo(@TempDir Path dir) throws Exception {
        var path = dir.resolve("user.txt");
        var stroke = line(0,0,0,60,60,60);
        model.teach(path,"Esquina",stroke);
        var copy = GestureModel.load(path);
        assertEquals("Esquina",copy.predict(line(10,5,11,98,105,96)).name());
        copy.undo(path);
        assertEquals(0,GestureModel.load(path).custom());
    }

    @Test void stationaryMouse() {
        assertThrows(IllegalArgumentException.class, () -> model.predict(line(2,2,2,2)));
    }
}
