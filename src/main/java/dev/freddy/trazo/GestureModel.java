package dev.freddy.trazo;

import java.util.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.stream.Collectors;

final class GestureModel {
    static final int N = 48;
    record Point(double x, double y) {
        double distance(Point p) { return Math.hypot(x - p.x, y - p.y); }
    }
    record Sample(String name, List<Point> points) {}
    record Prediction(String name, double distance, double margin, boolean accepted) {
        String describe() {
            return "%s  ·  distancia %.3f  ·  margen %.3f".formatted(
                    accepted ? name : "Duda entre gestos, candidato " + name, distance, margin);
        }
    }

    private final List<Sample> samples = new ArrayList<>();
    private final int builtIn;

    GestureModel() {
        add("Derecha", line(0,0, 100,0));
        add("Izquierda", line(100,0, 0,0));
        add("Arriba", line(0,100, 0,0));
        add("Abajo", line(0,0, 0,100));
        add("Marca", line(0,50, 32,85, 100,0));
        add("Pico", line(0,90, 50,0, 100,90));
        add("Zeta", line(0,0, 100,0, 0,100, 100,100));
        builtIn = samples.size();
    }

    static List<Point> line(double... coordinates) {
        var points = new ArrayList<Point>();
        for (int i = 0; i < coordinates.length; i += 2)
            points.add(new Point(coordinates[i],coordinates[i+1]));
        return points;
    }

    // Muestrear por distancia recorrida evita que una pausa del mouse deforme el gesto.
    static List<Point> normalize(List<Point> path) {
        if (path.size() < 2) throw new IllegalArgumentException("Dibuja una línea más larga");
        double[] cumulative = new double[path.size()];
        for (int i = 1; i < path.size(); i++)
            cumulative[i] = cumulative[i-1] + path.get(i-1).distance(path.get(i));
        double length = cumulative[path.size()-1];
        if (!Double.isFinite(length) || length < 0.00001) throw new IllegalArgumentException("Trazo vacío");
        var points = new ArrayList<Point>();
        int j = 1;
        for (int i = 0; i < N; i++) {
            double target = length * ((double)i/(N-1));
            while (j < path.size()-1 && (cumulative[j] < target || cumulative[j] == cumulative[j-1])) j++;
            var a = path.get(j-1);
            var b = path.get(j);
            double span = cumulative[j] - cumulative[j-1];
            double f = span == 0 ? 0 : (target-cumulative[j-1])/span;
            points.add(new Point(a.x+f*(b.x-a.x), a.y+f*(b.y-a.y)));
        }
        var xs = points.stream().mapToDouble(Point::x).summaryStatistics();
        var ys = points.stream().mapToDouble(Point::y).summaryStatistics();
        double scale = Math.max(xs.getMax()-xs.getMin(), ys.getMax()-ys.getMin());
        if (scale < 1e-8) throw new IllegalArgumentException("No hay desplazamiento suficiente");
        return points.stream().map(p -> new Point((p.x-xs.getAverage())/scale,
                (p.y-ys.getAverage())/scale)).toList();
    }

    void add(String name, List<Point> points) {
        if (name == null || !name.strip().matches("[\\p{L}0-9 _-]{1,32}"))
            throw new IllegalArgumentException("Usa letras, dígitos o guiones, hasta 32 caracteres");
        samples.add(new Sample(name.strip(),normalize(points)));
    }

    int custom() { return samples.size()-builtIn; }

    Prediction predict(List<Point> path) {
        var input = normalize(path);
        Map<String,Double> best = new TreeMap<>();
        for (var sample : samples) {
            double sum = 0;
            for (int i = 0; i < N; i++) sum += input.get(i).distance(sample.points.get(i));
            best.merge(sample.name, sum/N, Math::min);
        }
        var sorted = best.entrySet().stream().sorted(Map.Entry.comparingByValue()).toList();
        var winner = sorted.getFirst();
        double distance = winner.getValue(), gap = sorted.get(1).getValue()-distance;
        return new Prediction(winner.getKey(),distance,gap,distance <= 0.15 && gap >= 0.035);
    }

    static GestureModel load(Path file) throws IOException {
        var model = new GestureModel();
        if (Files.exists(file)) {
            for (var row : Files.readAllLines(file)) {
                var fields = row.split(";",-1);
                if (fields.length != 2*N+1 || !fields[0].matches("[\\p{L}0-9 _-]{1,32}"))
                    throw new IOException("Muestra inválida");
                double[] coords = Arrays.stream(fields).skip(1).mapToDouble(Double::parseDouble).toArray();
                if (Arrays.stream(coords).anyMatch(x -> !Double.isFinite(x) || Math.abs(x)>2))
                    throw new IOException("Coordenadas inválidas");
                model.samples.add(new Sample(fields[0],List.copyOf(line(coords))));
            }
        }
        return model;
    }

    void teach(Path file,String name,List<Point> points) throws IOException {
        add(name,points);
        try { save(file); }
        catch (IOException ex) { samples.removeLast(); throw ex; }
    }

    void undo(Path file) throws IOException {
        if (custom() == 0) throw new IllegalArgumentException("Sin ejemplos personales");
        var removed = samples.removeLast();
        try { save(file); }
        catch (IOException ex) { samples.add(removed); throw ex; }
    }

    private void save(Path file) throws IOException {
        var rows = samples.stream().skip(builtIn).map(s -> s.name + ";" + s.points.stream()
                .map(p -> p.x + ";" + p.y).collect(Collectors.joining(";"))).toList();
        var parent = Files.createDirectories(file.toAbsolutePath().getParent());
        var tmp = Files.createTempFile(parent,"trazo",".tmp");
        try {
            Files.write(tmp,rows);
            Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
    }
}
