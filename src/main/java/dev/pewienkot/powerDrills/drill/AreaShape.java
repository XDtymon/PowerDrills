package dev.pewienkot.powerDrills.drill;

import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

import java.util.ArrayList;
import java.util.List;

/**
 * Size of the area broken by one mining action: <code>width x height x depth</code>.
 * The area is centered on the mined block. The depth goes <b>into</b> the mined block.
 * <p>
 * Looking at a wall: width is left-right, height is up-down, depth goes into the wall.
 * Mining the top or the bottom of a block: width is the X axis, height is the Z axis, depth goes down / up.
 *
 * @param width  Size on the 1st axis
 * @param height Size on the 2nd axis
 * @param depth  How many layers go into the block, <code>1</code> is a flat area
 */
public record AreaShape(int width, int height, int depth) {

    /**
     * @param raw Text like <code>3x3x1</code> or <code>3x3</code> [depth 1]
     * @throws IllegalArgumentException if the text is not valid
     */
    public static AreaShape parse(String raw) {
        String[] parts = raw.trim().toLowerCase().split("x");
        if (parts.length < 2 || parts.length > 3) throw new IllegalArgumentException("Invalid size: " + raw);

        try {
            int width = Integer.parseInt(parts[0].trim());
            int height = Integer.parseInt(parts[1].trim());
            int depth = parts.length == 3 ? Integer.parseInt(parts[2].trim()) : 1;

            if (width < 1 || height < 1 || depth < 1 || width > 15 || height > 15 || depth > 15) {
                throw new IllegalArgumentException("Size must be between 1 and 15: " + raw);
            }
            return new AreaShape(width, height, depth);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid size: " + raw);
        }
    }

    /** @return Text like <code>3x3x1</code> **/
    public String text() {
        return width + "x" + height + "x" + depth;
    }

    /**
     * @param origin The block mined by the player
     * @param face   The side of the block the player is mining
     * @return All blocks of the area, <b>without</b> the origin
     */
    public List<Block> blocks(Block origin, BlockFace face) {

        // Axes of the area, depending on the mined side
        int[] widthAxis;
        int[] heightAxis;
        switch (face) {
            case UP, DOWN -> {
                widthAxis = new int[]{1, 0, 0};
                heightAxis = new int[]{0, 0, 1};
            }
            case EAST, WEST -> {
                widthAxis = new int[]{0, 0, 1};
                heightAxis = new int[]{0, 1, 0};
            }
            default -> { // NORTH, SOUTH
                widthAxis = new int[]{1, 0, 0};
                heightAxis = new int[]{0, 1, 0};
            }
        }

        // The depth goes against the side the player looks at
        BlockFace inward = face.getOppositeFace();

        List<Block> blocks = new ArrayList<>();
        for (int w = -((width - 1) / 2); w <= width / 2; w++) {
            for (int h = -((height - 1) / 2); h <= height / 2; h++) {
                for (int d = 0; d < depth; d++) {
                    if (w == 0 && h == 0 && d == 0) continue;

                    blocks.add(origin.getRelative(
                            widthAxis[0] * w + heightAxis[0] * h + inward.getModX() * d,
                            widthAxis[1] * w + heightAxis[1] * h + inward.getModY() * d,
                            widthAxis[2] * w + heightAxis[2] * h + inward.getModZ() * d
                    ));
                }
            }
        }
        return blocks;
    }

}
