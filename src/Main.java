import javafx.animation.*;
import javafx.application.Application;
import javafx.event.Event;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.ArrayList;

public class Main extends Application {

    ArrayList<PointCluster> clusters = new ArrayList<>();
    ArrayList<PointCluster> alreadyGeneratedClusters = new ArrayList<>();
    ArrayList<ConnectedCurve> connectedCurves = new ArrayList<>();
    Path path;
    PathTransition transition;

    PointCluster activeCluster = null;
    PointCluster firstCluster = null;

    Group carWrapper;
    Rectangle car = new Rectangle(8,12, Color.RED);
    int samples = 500;

    double roadWidth = 50;
    double maxOffset = roadWidth / 2 - car.getWidth() / 2 - 5;

    @Override
    public void start(Stage primaryStage) throws Exception {
        primaryStage.setTitle("Making paths with bezier curves");

        Pane map = new Pane();
        map.setPrefSize(600, 500);

        map.setOnMousePressed(e -> {
            if (e.getButton() != MouseButton.PRIMARY)
                return;

            PointCluster cluster = new PointCluster();
            activeCluster = cluster;

            if (alreadyGeneratedClusters.isEmpty() && clusters.isEmpty())
                firstCluster = cluster;

            Circle mainPoint = new Circle(8, Color.WHITE);
            Circle point1 = new Circle(4, Color.WHITE);
            Circle point2 = new Circle(4, Color.WHITE);

            mainPoint.setStroke(Color.BLACK);
            mainPoint.setStrokeWidth(3);

            point1.setStroke(Color.BLACK);
            point1.setStrokeWidth(2);

            point2.setStroke(Color.DARKGRAY);
            point2.setStrokeWidth(2);

            mainPoint.setCenterX(e.getX());
            mainPoint.setCenterY(e.getY());

            Line line1 = new Line();
            Line line2 = new Line();

            line1.setStroke(Color.BLACK);
            line1.setStrokeWidth(2);

            line2.setStroke(Color.DARKGRAY);
            line2.setStrokeWidth(2);

            cluster.main = mainPoint;
            cluster.sub1 = point1;
            cluster.sub2 = point2;
            cluster.line1 = line1;
            cluster.line2 = line2;

            clusters.add(cluster);

            map.getChildren().addAll(cluster.line1, cluster.line2, cluster.main, cluster.sub1, cluster.sub2);

            cluster.sub1.setOnMousePressed(Event::consume);
            cluster.sub2.setOnMousePressed(Event::consume);
            cluster.main.setOnMousePressed(Event::consume);

            attachMainHandler(cluster, map);
            attachSub1Handler(cluster, map);
            attachSub2Handler(cluster, map);
        });

        map.setOnMouseDragged(e -> {
            if (activeCluster == null)
                return;

            Circle main = activeCluster.main;
            Circle sub1 = activeCluster.sub1;
            Circle sub2 = activeCluster.sub2;

            Line line1 = activeCluster.line1;
            Line line2 = activeCluster.line2;

            double mx = e.getX();
            double my = e.getY();

            double px = main.getCenterX();
            double py = main.getCenterY();

            sub2.setCenterX(mx);
            sub2.setCenterY(my);

            sub1.setCenterX(2 * px - mx);
            sub1.setCenterY(2 * py - my);

            line2.setStartX(mx);
            line2.setStartY(my);
            line2.setEndX(px);
            line2.setEndY(py);

            line1.setStartX(sub1.getCenterX());
            line1.setStartY(sub1.getCenterY());
            line1.setEndX(px);
            line1.setEndY(py);
        });

        map.setOnMouseReleased(e -> {
            activeCluster = null;
        });

        Button generateCurveButton = new Button("Create Curve");
        Button createRoadButton = new Button("Generate Road");
        Button createCarButton = new Button("Create Car");
        Button playButton = new Button("Play");
        Button clearCurveButton = new Button("Clear");

        HBox buttonHBox = new HBox(20, generateCurveButton, createRoadButton, createCarButton, playButton,  clearCurveButton);
        buttonHBox.setAlignment(Pos.CENTER);

        generateCurveButton.setOnMousePressed(e -> {
            if (clusters.size() < 2) {
                if (alreadyGeneratedClusters.isEmpty())
                    return;

                PointCluster last = clusters.getLast();

                if (last == firstCluster)
                    return;

                firstCluster.lastEnteredSub1 = !firstCluster.lastEnteredSub1;

                ConnectedCurve cc = generateCurve(last, firstCluster);
                cc.curve.setFill(null);
                cc.curve.setStroke(Color.RED);
                cc.curve.setStrokeWidth(2);

                map.getChildren().add(cc.curve);
                connectedCurves.add(cc);
            }

            if (!alreadyGeneratedClusters.isEmpty())
                alreadyGeneratedClusters.removeLast();

            alreadyGeneratedClusters.addAll(clusters);

            for(int i = 0; i < clusters.size()-1; i++) {
                ConnectedCurve cc = generateCurve(clusters.get(i), clusters.get(i+1));
                cc.curve.setFill(null);
                cc.curve.setStroke(Color.RED);
                cc.curve.setStrokeWidth(2);
                map.getChildren().add(cc.curve);
                connectedCurves.add(cc);
            }
            PointCluster c = clusters.getLast();

            clusters.clear();
            clusters.add(c);
        });

        clearCurveButton.setOnMousePressed(e -> {
            map.getChildren().clear();
            clusters.clear();
            alreadyGeneratedClusters.clear();
            connectedCurves.clear();
        });

        createRoadButton.setOnMousePressed(e -> {
            path = curvesToPath(Color.BLACK, (int) roadWidth, false);
            map.getChildren().clear();
            map.getChildren().add(path);
            map.getChildren().add(curvesToPath(Color.YELLOW, 2, true));
            clusters.clear();
            alreadyGeneratedClusters.clear();

            transition = new PathTransition();
            transition.setPath(path);
            transition.setInterpolator(Interpolator.LINEAR);
            transition.setCycleCount(PathTransition.INDEFINITE);
            transition.setOrientation(PathTransition.OrientationType.ORTHOGONAL_TO_TANGENT);
        });

        createCarButton.setOnMousePressed(e -> {
            carWrapper = new Group();
            car = new Rectangle(12, 8, Color.RED);
            carWrapper.getChildren().add(car);
            map.getChildren().add(carWrapper);
        });

        playButton.setOnMousePressed( e-> {
            ArrayList<PathSegment> segments = buildSegments(connectedCurves);
            double offset = 5 + car.getWidth();
            double duration = 30;
            animateCarAlongPath(carWrapper, segments, offset, duration);
        });

        VBox root = new VBox(10, buttonHBox, map);
        root.setPadding(new Insets(10));
        primaryStage.setScene(new Scene(root, 600, 600));
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }

    private void attachMainHandler(PointCluster cluster, Pane map) {
        cluster.main.setOnMouseClicked(e -> {
            if (e.getButton() != MouseButton.SECONDARY)
                return;

            e.consume();

            map.getChildren().removeAll(
                    cluster.main,
                    cluster.sub1,
                    cluster.sub2,
                    cluster.line1,
                    cluster.line2
            );

            if (cluster.equals(firstCluster))
                firstCluster = null;
            clusters.remove(cluster);
        });

        cluster.main.setOnMouseDragged(e -> {
            if (e.getButton() != MouseButton.PRIMARY)
                return;

            e.consume();

            double oldX = cluster.main.getCenterX();
            double oldY = cluster.main.getCenterY();

            double newX = e.getX();
            double newY = e.getY();

            double dx = newX - oldX;
            double dy = newY - oldY;

            cluster.main.setCenterX(newX);
            cluster.main.setCenterY(newY);

            if (cluster.sub1 != null) {
                cluster.sub1.setCenterX(cluster.sub1.getCenterX() + dx);
                cluster.sub1.setCenterY(cluster.sub1.getCenterY() + dy);
            }
            if (cluster.sub2 != null) {
                cluster.sub2.setCenterX(cluster.sub2.getCenterX() + dx);
                cluster.sub2.setCenterY(cluster.sub2.getCenterY() + dy);
            }

            if (cluster.line1 != null) {
                cluster.line1.setStartX(cluster.line1.getStartX() + dx);
                cluster.line1.setStartY(cluster.line1.getStartY() + dy);
                cluster.line1.setEndX(newX); cluster.line1.setEndY(newY);
            }
            if (cluster.line2 != null) {
                cluster.line2.setStartX(cluster.line2.getStartX() + dx);
                cluster.line2.setStartY(cluster.line2.getStartY() + dy);
                cluster.line2.setEndX(newX); cluster.line2.setEndY(newY);
            }

            for (ConnectedCurve cc : connectedCurves) {
                if (cc.a == cluster || cc.b == cluster) {
                    updateCurveGeometry(cc);
                }
            }
        });
    }

    private void attachSub1Handler(PointCluster cluster, Pane map) {
        cluster.sub1.setOnMouseClicked(e -> {
            if (e.getButton() != MouseButton.SECONDARY)
                return;

            e.consume();

            cluster.sub1.setOnMouseClicked(null);
            cluster.sub1.setOnMouseDragged(null);

            map.getChildren().removeAll(cluster.sub1, cluster.line1);
            cluster.sub1 = null;
            cluster.line1 = null;
            cluster.sub2.setStroke(Color.BLACK);
            cluster.line2.setStroke(Color.BLACK);
            //regenerateCurve(cluster);
        });

        cluster.sub1.setOnMouseDragged(e -> {
            if (e.getButton() != MouseButton.PRIMARY)
                return;

            e.consume();

            if (cluster.sub1 == null)
                return;

            double mx = e.getX();
            double my = e.getY();

            double px = cluster.main.getCenterX();
            double py = cluster.main.getCenterY();

            cluster.sub1.setCenterX(mx);
            cluster.sub1.setCenterY(my);
            cluster.line1.setStartX(mx);
            cluster.line1.setStartY(my);

            if (cluster.sub2 != null) {
                cluster.sub2.setCenterX(2 * px - mx);
                cluster.sub2.setCenterY(2 * py - my);

                if (cluster.line2 != null) {
                    cluster.line2.setStartX(cluster.sub2.getCenterX());
                    cluster.line2.setStartY(cluster.sub2.getCenterY());
                    cluster.line2.setEndX(px);
                    cluster.line2.setEndY(py);
                }
            }

            for (ConnectedCurve cc : connectedCurves) {
                if (cc.a == cluster || cc.b == cluster) {
                    updateCurveGeometry(cc);
                }
            }
            e.consume();
        });
    }

    private void attachSub2Handler(PointCluster cluster, Pane map) {
        cluster.sub2.setOnMouseClicked(e -> {
            if (e.getButton() != MouseButton.SECONDARY)
                return;

            e.consume();

            map.getChildren().removeAll(cluster.sub2, cluster.line2);

            cluster.sub2.setOnMouseClicked(null);
            cluster.sub2.setOnMouseDragged(null);

            cluster.sub2 = null;
            cluster.line2 = null;
            //regenerateCurve(cluster);
        });

        cluster.sub2.setOnMouseDragged(e -> {
            if (e.getButton() != MouseButton.PRIMARY)
                return;

            e.consume();

            if (cluster.sub2 == null)
                return;

            double mx = e.getX();
            double my = e.getY();

            double px = cluster.main.getCenterX();
            double py = cluster.main.getCenterY();

            cluster.sub2.setCenterX(mx);
            cluster.sub2.setCenterY(my);
            cluster.line2.setStartX(mx);
            cluster.line2.setStartY(my);

            if (cluster.sub1 != null) {
                cluster.sub1.setCenterX(2 * px - mx);
                cluster.sub1.setCenterY(2 * py - my);

                if (cluster.line1 != null) {
                    cluster.line1.setStartX(cluster.sub1.getCenterX());
                    cluster.line1.setStartY(cluster.sub1.getCenterY());
                    cluster.line1.setEndX(px);
                    cluster.line1.setEndY(py);
                }
            }

            for (ConnectedCurve cc : connectedCurves) {
                if (cc.a == cluster || cc.b == cluster) {
                    updateCurveGeometry(cc);
                }
            }
            e.consume();
        });
    }

    public ConnectedCurve generateCurve(PointCluster a, PointCluster b) {
        Circle aOut, bIn;

        // Determine a's outgoing control point
        aOut = a.lastEnteredSub1 ? a.sub2 : a.sub1;

        // Determine b's incoming control point
        bIn = b.lastEnteredSub1 ? b.sub2 : b.sub1;

        CubicCurve curve = new CubicCurve(
                a.main.getCenterX(), a.main.getCenterY(),
                aOut.getCenterX(), aOut.getCenterY(),
                bIn.getCenterX(), bIn.getCenterY(),
                b.main.getCenterX(), b.main.getCenterY()
        );

        // Record entering direction for b (for NEXT time)
        b.lastEnteredSub1 = (bIn == b.sub1);

        return new ConnectedCurve(curve, a, b, aOut, bIn);
    }

    public void updateCurveGeometry(ConnectedCurve cc) {
        CubicCurve curve = cc.curve;

        curve.setStartX(cc.a.main.getCenterX());
        curve.setStartY(cc.a.main.getCenterY());

        curve.setControlX1(cc.aControlUsed.getCenterX());
        curve.setControlY1(cc.aControlUsed.getCenterY());

        curve.setControlX2(cc.bControlUsed.getCenterX());
        curve.setControlY2(cc.bControlUsed.getCenterY());

        curve.setEndX(cc.b.main.getCenterX());
        curve.setEndY(cc.b.main.getCenterY());
    }

    public Path curvesToPath(Color strokeColor, int strokeWidth, boolean dashed) {
        Path p = new Path();
        boolean first = true;

        for (ConnectedCurve cc: connectedCurves) {
            CubicCurve c = cc.curve;
            if (first) {
                p.getElements().add(new MoveTo(c.getStartX(), c.getStartY()));
                first = false;
            }
            p.getElements().add(new CubicCurveTo(
                    c.getControlX1(), c.getControlY1(),
                    c.getControlX2(), c.getControlY2(),
                    c.getEndX(), c.getEndY()
            ));
        }

        p.setStroke(strokeColor);
        p.setStrokeWidth(strokeWidth);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        //p.setStrokeLineJoin(StrokeLineJoin.BEVEL);
        if (dashed)
            p.getStrokeDashArray().setAll(4.0, 10.0);
        p.setFill(null);
        return p;
    }

    private Point2D getCubicCurvePoint(CubicCurve curve, double t) {
        double x = Math.pow(1 - t, 3) * curve.getStartX()
                + 3 * t * Math.pow(1 - t, 2) * curve.getControlX1()
                + 3 * (1 - t) * Math.pow(t, 2) * curve.getControlX2()
                + Math.pow(t, 3) * curve.getEndX();

        double y = Math.pow(1 - t, 3) * curve.getStartY()
                + 3 * t * Math.pow(1 - t, 2) * curve.getControlY1()
                + 3 * (1 - t) * Math.pow(t, 2) * curve.getControlY2()
                + Math.pow(t, 3) * curve.getEndY();
        return new Point2D(x, y);
    }

    private Point2D getCubicCurveTangent(CubicCurve curve, double t) {
        double dx = -3 * Math.pow(1 - t, 2) * curve.getStartX()
                + 3 * Math.pow(1 - t, 2) * curve.getControlX1()
                - 6 * t * (1 - t) * curve.getControlX1()
                + 6 * t * (1 - t) * curve.getControlX2()
                - 3 * Math.pow(t, 2) * curve.getControlX2()
                + 3 * Math.pow(t, 2) * curve.getEndX();

        double dy = -3 * Math.pow(1 - t, 2) * curve.getStartY()
                + 3 * Math.pow(1 - t, 2) * curve.getControlY1()
                - 6 * t * (1 - t) * curve.getControlY1()
                + 6 * t * (1 - t) * curve.getControlY2()
                - 3 * Math.pow(t, 2) * curve.getControlY2()
                + 3 * Math.pow(t, 2) * curve.getEndY();

        return new Point2D(dx, dy).normalize();
    }

    private double approximateCurveLength(CubicCurve curve) {
        double length = 0;
        Point2D prev = getCubicCurvePoint(curve, 0);
        for (int i = 1; i <= samples; i++) {
            double t = i / (double) samples;
            Point2D pt = getCubicCurvePoint(curve, t);
            length += pt.distance(prev);
            prev = pt;
        }
        return length;
    }

    private ArrayList<PathSegment> buildSegments(ArrayList<ConnectedCurve> connectedCurves) {
        ArrayList<PathSegment> segments = new ArrayList<>();
        double total = 0;
        for (ConnectedCurve cc : connectedCurves) {
            double len = approximateCurveLength(cc.curve);
            total += len;
            segments.add(new PathSegment(cc.curve, len, total));
        }
        return segments;
    }

    private Point2D getPointAlongPath(ArrayList<PathSegment> segments, double t) {
        if (segments.isEmpty()) return new Point2D(0,0);

        double totalLength = segments.getLast().cumulativeLength;
        double distance = t * totalLength;

        for (int i = 0; i < segments.size(); i++) {
            PathSegment seg = segments.get(i);
            double segStart = i == 0 ? 0 : segments.get(i - 1).cumulativeLength;
            if (distance <= seg.cumulativeLength) {
                double localT = (distance - segStart) / seg.length;
                return getCubicCurvePoint(seg.curve, localT);
            }
        }

        // fallback to last segment end
        PathSegment last = segments.getLast();
        return getCubicCurvePoint(last.curve, 1.0);
    }

    private Point2D getTangentAlongPath(ArrayList<PathSegment> segments, double t) {
        if (segments.isEmpty()) return new Point2D(1,0);

        double totalLength = segments.getLast().cumulativeLength;
        double distance = t * totalLength;

        for (int i = 0; i < segments.size(); i++) {
            PathSegment seg = segments.get(i);
            double segStart = i == 0 ? 0 : segments.get(i - 1).cumulativeLength;
            if (distance <= seg.cumulativeLength) {
                double localT = (distance - segStart) / seg.length;
                return getCubicCurveTangent(seg.curve, localT);
            }
        }

        PathSegment last = segments.getLast();
        return getCubicCurveTangent(last.curve, 1.0);
    }

    private void animateCarAlongPath(Group carWrapper, ArrayList<PathSegment> segments, double offset, double durationSeconds) {
        Timeline timeline = new Timeline(new KeyFrame(Duration.millis(16), e -> {
            long time = System.currentTimeMillis() % (long)(durationSeconds * 1000);
            double t = time / (durationSeconds * 1000); // 0..1

            Point2D pos = getPointAlongPath(segments, t);
            Point2D tangent = getTangentAlongPath(segments, t);

            // perpendicular vector to path tangent
            Point2D perp = new Point2D(-tangent.getY(), tangent.getX()).normalize();

            // clamp offset to road boundaries
            double clampedOffset = Math.max(-maxOffset, Math.min(offset, maxOffset));

            carWrapper.setLayoutX(pos.getX() + perp.getX() * clampedOffset);
            carWrapper.setLayoutY(pos.getY() + perp.getY() * clampedOffset);

            double angle = Math.atan2(tangent.getY(), tangent.getX()) * 180 / Math.PI;
            carWrapper.setRotate(angle);
        }));
        timeline.setCycleCount(Animation.INDEFINITE);
        timeline.play();
    }
}