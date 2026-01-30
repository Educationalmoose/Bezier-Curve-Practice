import javafx.scene.shape.Circle;
import javafx.scene.shape.CubicCurve;

public class ConnectedCurve {
    public CubicCurve curve;
    public PointCluster a, b;

    public Circle aControlUsed;
    public Circle bControlUsed;

    public ConnectedCurve(CubicCurve curve, PointCluster a, PointCluster b,
                          Circle aControlUsed, Circle bControlUsed) {
        this.curve = curve;
        this.a = a;
        this.b = b;
        this.aControlUsed = aControlUsed;
        this.bControlUsed = bControlUsed;
    }
}