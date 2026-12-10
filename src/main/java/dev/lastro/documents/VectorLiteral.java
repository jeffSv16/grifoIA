package dev.lastro.documents;

public final class VectorLiteral {

    private VectorLiteral() {
    }

    public static String format(float[] vector) {
        StringBuilder builder = new StringBuilder(vector.length * 4);
        builder.append('[');
        for (int index = 0; index < vector.length; index++) {
            if (index > 0) {
                builder.append(',');
            }
            builder.append(Float.toString(vector[index]));
        }
        builder.append(']');
        return builder.toString();
    }
}
