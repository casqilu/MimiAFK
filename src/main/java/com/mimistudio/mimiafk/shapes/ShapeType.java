package com.mimistudio.mimiafk.shapes;

public enum ShapeType {
    CUBOID,
    CYLINDER;

    public static ShapeType fromString(String value) {
        if (value == null) return CUBOID;
        try {
            return valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return CUBOID;
        }
    }
}
