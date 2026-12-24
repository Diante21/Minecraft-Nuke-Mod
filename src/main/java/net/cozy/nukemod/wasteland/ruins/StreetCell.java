package net.cozy.nukemod.wasteland.ruins;

/** One stretch of street between two crossings. Cell c lies between the crossings c and c + 1 of its street. */
record StreetCell(boolean alongX, int street, int cell) {

    int x(int minX) {
        return minX + (alongX ? cell * PITCH + RuinsStructure.ROAD : street * PITCH);
    }

    int z(int minZ) {
        return minZ + (alongX ? street * PITCH : cell * PITCH + RuinsStructure.ROAD);
    }

    /** The column and row of the lot on the side where the local x is above 6. */
    int lotColumn() {
        return alongX ? cell : street;
    }

    int lotRow() {
        return alongX ? street - 1 : cell;
    }

    static final int PITCH = RuinsStructure.LOT + RuinsStructure.ROAD;
}
