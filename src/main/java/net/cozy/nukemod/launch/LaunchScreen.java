package net.cozy.nukemod.launch;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

/** Where to send the missile. The button has to be pressed twice. */
final class LaunchScreen extends Screen {

    private static final int WIDTH = 220, HEIGHT = 156;
    private static final int GREEN = 0x60E070, RED = 0xFF6050, GRAY = 0xA0A8A0, YELLOW = 0xFFD040;
    private static String lastX = "", lastZ = "";

    private final BlockPos console;
    private EditBox x, z;
    private Button button;
    private boolean sure;

    private LaunchScreen(BlockPos console) {
        super(Component.translatable("gui.nukemod.launch.title"));
        this.console = console;
    }

    static void open(BlockPos console) {
        Minecraft.getInstance().setScreen(new LaunchScreen(console));
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    @Override
    protected void init() {
        x = box(left() + 28, "X", x == null ? lastX : x.getValue());
        z = box(left() + 130, "Z", z == null ? lastZ : z.getValue());
        button = addRenderableWidget(Button.builder(Component.empty(), pressed -> press()).bounds(left() + 14, top() + 126, WIDTH - 28, 20).build());
        setInitialFocus(x);
        tick();
    }

    private EditBox box(int at, String name, String text) {
        EditBox box = new EditBox(font, at, top() + 28, 74, 18, Component.literal(name));
        box.setMaxLength(9);
        box.setFilter(typed -> typed.matches("-?\\d*"));
        box.setValue(text);
        box.setResponder(typed -> sure = false);
        return addRenderableWidget(box);
    }

    @Nullable
    private static Integer number(EditBox box) {
        try {
            return Integer.valueOf(box.getValue());
        } catch (NumberFormatException e) {
            return null; // still empty
        }
    }

    private void press() {
        Integer toX = number(x), toZ = number(z);
        if (toX == null || toZ == null) return;
        if (!sure) {
            sure = true;
            return;
        }
        lastX = x.getValue();
        lastZ = z.getValue();
        LaunchNetwork.launch(console, toX, toZ);
        onClose();
    }

    @Override
    public void tick() {
        x.tick();
        z.tick();
        Integer toX = number(x), toZ = number(z);
        button.active = toX != null && toZ != null && LaunchConsoleBlock.problem(minecraft.player, console, toX, toZ) == null;
        if (!button.active) sure = false;
        button.setMessage(Component.translatable(sure ? "gui.nukemod.launch.sure" : "gui.nukemod.launch.button")
                .withStyle(sure ? ChatFormatting.RED : ChatFormatting.WHITE, ChatFormatting.BOLD));
        if (minecraft.player.distanceToSqr(console.getCenter()) > 64) onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = left(), top = top();
        graphics.fill(left - 2, top - 2, left + WIDTH + 2, top + HEIGHT + 2, 0xFF8A6A20);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xFF10140F);
        for (int stripe = 0; stripe < WIDTH; stripe += 20) graphics.fill(left + stripe, top, left + stripe + 10, top + 4, 0xFFF0C040);
        graphics.drawCenteredString(font, title, width / 2, top + 11, YELLOW);
        graphics.drawString(font, "X", left + 16, top + 33, GRAY);
        graphics.drawString(font, "Z", left + 118, top + 33, GRAY);

        check(graphics, 56, "keys", LaunchConsoleBlock.hasKeys(minecraft.player));
        check(graphics, 69, "warhead", LaunchConsoleBlock.hasWarhead(minecraft.player));

        Integer toX = number(x), toZ = number(z);
        if (toX == null || toZ == null) {
            line(graphics, 88, Component.translatable("gui.nukemod.launch.enter"), GRAY);
        } else {
            int away = (int) Math.hypot(toX - minecraft.player.getX(), toZ - minecraft.player.getZ());
            String problem = LaunchConsoleBlock.problem(minecraft.player, console, toX, toZ);
            line(graphics, 88, Component.translatable("gui.nukemod.launch.distance", away, LaunchConsoleBlock.FLIGHT_SECONDS), GRAY);
            if ("too_far".equals(problem) || "no_sky".equals(problem)) {
                line(graphics, 101, Component.translatable("gui.nukemod.launch." + problem, LaunchConsoleBlock.RANGE), RED);
            } else if (away < LaunchClient.dangerRadius()) {
                line(graphics, 101, Component.translatable("gui.nukemod.launch.too_close"), RED);
            } else {
                line(graphics, 101, Component.translatable("gui.nukemod.launch.safe"), GREEN);
            }
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void check(GuiGraphics graphics, int y, String what, boolean ok) {
        line(graphics, y, Component.literal(ok ? "\u2714 " : "\u2718 ").append(Component.translatable("gui.nukemod.launch." + what)), ok ? GREEN : RED);
    }

    private void line(GuiGraphics graphics, int y, Component text, int color) {
        graphics.drawString(font, text, left() + 16, top() + y, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
