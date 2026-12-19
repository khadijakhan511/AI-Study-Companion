package contracts;

/** Anything whose performance can be expressed as a percentage and a short label. */
public interface Analyzable {
    double calculatePercentage();

    String getAnalysisLabel();
}
