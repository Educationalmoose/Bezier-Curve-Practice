import javafx.scene.shape.CubicCurve;

public class PathSegment {
    CubicCurve curve;
    double length;
    double cumulativeLength;

    PathSegment(CubicCurve curve, double length, double cumulativeLength) {
        this.curve = curve;
        this.length = length;
        this.cumulativeLength = cumulativeLength;
    }
}
