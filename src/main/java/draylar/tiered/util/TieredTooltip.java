package draylar.tiered.util;

import java.util.List;

import org.joml.Vector2ic;

import draylar.tiered.api.BorderTemplate;
import draylar.tiered.config.ConfigInit;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class TieredTooltip {

    // Old GuiGraphics.blit(id, x, y, u, v, width, height, texWidth, texHeight)
    // shape, rebuilt on top of GuiGraphicsExtractor's corner-based blit(id,
    // x0,y0,x1,y1, u0,u1,v0,v1) - that overload takes u0/u1/v0/v1 as already-
    // normalized 0..1 texture coordinates, not raw pixel offsets, so they must
    // be divided by the real texture size here (see tonight's LevelZ port for
    // the same bug/fix, confirmed via the real decompiled GuiGraphicsExtractor).
    private static void blit(GuiGraphicsExtractor context, Identifier texture, int x, int y, int u, int v, int width, int height, int texWidth, int texHeight) {
        context.blit(texture, x, y, x + width, y + height, (float) u / texWidth, (float) (u + width) / texWidth, (float) v / texHeight, (float) (v + height) / texHeight);
    }

    public static void renderTieredTooltipFromComponents(GuiGraphicsExtractor context, Font textRenderer, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner,
            BorderTemplate borderTemplate) {
        if (components.isEmpty()) {
            return;
        }
        int i = 0;
        int j = components.size() == 1 ? -2 : 0;
        for (ClientTooltipComponent tooltipComponent : components) {
            if (tooltipComponent == null) {
                continue;
            }
            int k = tooltipComponent.getWidth(textRenderer);
            if (k > i) {
                i = k;
            }
            j += tooltipComponent.getHeight(textRenderer);
        }
        if (i < 64) {
            i = 64;
        }
        if (j < 16) {
            j = 16;
        }

        int l = i;
        int m = j;

        Vector2ic vector2ic = positioner.positionTooltip(context.guiWidth(), context.guiHeight(), x, y, l, m);
        int n = vector2ic.x();
        int o = vector2ic.y();
        context.pose().pushMatrix();

        int backgroundColor = borderTemplate.getBackgroundGradient();
        int colorStart = borderTemplate.getStartGradient();
        int colorEnd = borderTemplate.getEndGradient();

        renderTooltipBackground(context, n, o, l, m, backgroundColor, colorStart, colorEnd);
        int q = o;
        int r;
        ClientTooltipComponent tooltipComponent2;
        for (r = 0; r < components.size(); ++r) {
            int nameCentering = 0;
            tooltipComponent2 = components.get(r);
            if (r == 0 && ConfigInit.CONFIG.centerName) {
                nameCentering = i / 2 - tooltipComponent2.getWidth(textRenderer) / 2;
            }
            tooltipComponent2.extractText(context, textRenderer, n + nameCentering, q);
            q += tooltipComponent2.getHeight(textRenderer) + (r == 0 ? 2 : 0);
        }
        q = o;
        for (r = 0; r < components.size(); ++r) {
            tooltipComponent2 = components.get(r);
            tooltipComponent2.extractImage(textRenderer, n, q, l, m, context);
            q += tooltipComponent2.getHeight(textRenderer) + (r == 0 ? 2 : 0);
        }
        context.pose().popMatrix();

        int border = borderTemplate.getIndex();
        int secondHalf = border > 7 ? 1 : 0;
        if (border > 7) {
            border -= 8;
        }

        context.pose().pushMatrix();
        // left top corner
        blit(context, borderTemplate.getIdentifier(), n - 6, o - 6, 0 + secondHalf * 64, 0 + border * 16, 8, 8, 128, 128);
        // right top corner
        blit(context, borderTemplate.getIdentifier(), n + l - 2, o - 6, 56 + secondHalf * 64, 0 + border * 16, 8, 8, 128, 128);

        // left down corner
        blit(context, borderTemplate.getIdentifier(), n - 6, o + m - 2, 0 + secondHalf * 64, 8 + border * 16, 8, 8, 128, 128);
        // right down corner
        blit(context, borderTemplate.getIdentifier(), n + l - 2, o + m - 2, 56 + secondHalf * 64, 8 + border * 16, 8, 8, 128, 128);

        // middle header
        blit(context, borderTemplate.getIdentifier(), (n - 6 + n + l + 6) / 2 - 24, o - 9, 8 + secondHalf * 64, 0 + border * 16, 48, 8, 128, 128);
        // bottom footer
        blit(context, borderTemplate.getIdentifier(), (n - 6 + n + l + 6) / 2 - 24, o + m + 1, 8 + secondHalf * 64, 8 + border * 16, 48, 8, 128, 128);

        context.pose().popMatrix();
    }

    // z-depth ordering (the old translate(0,0,z)/fill(...,z,...) params) no
    // longer exists in the 2D Matrix3x2fStack + deferred-draw model - GUI
    // elements are layered by submission order instead, so those params are
    // simply dropped rather than replaced.
    private static void renderTooltipBackground(GuiGraphicsExtractor context, int x, int y, int width, int height, int backgroundColor, int colorStart, int colorEnd) {
        int i = x - 3;
        int j = y - 3;
        int k = width + 6;
        int l = height + 6;
        renderHorizontalLine(context, i, j - 1, k, backgroundColor);
        renderHorizontalLine(context, i, j + l, k, backgroundColor);
        renderRectangle(context, i, j, k, l, backgroundColor);
        renderVerticalLine(context, i - 1, j, l, backgroundColor);
        renderVerticalLine(context, i + k, j, l, backgroundColor);
        renderBorder(context, i, j + 1, k, l, colorStart, colorEnd);
    }

    private static void renderBorder(GuiGraphicsExtractor context, int x, int y, int width, int height, int startColor, int endColor) {
        renderVerticalLine(context, x, y, height - 2, startColor, endColor);
        renderVerticalLine(context, x + width - 1, y, height - 2, startColor, endColor);
        renderHorizontalLine(context, x, y - 1, width, startColor);
        renderHorizontalLine(context, x, y - 1 + height - 1, width, endColor);
    }

    private static void renderVerticalLine(GuiGraphicsExtractor context, int x, int y, int height, int color) {
        context.fill(x, y, x + 1, y + height, color);
    }

    private static void renderVerticalLine(GuiGraphicsExtractor context, int x, int y, int height, int startColor, int endColor) {
        context.fillGradient(x, y, x + 1, y + height, startColor, endColor);
    }

    private static void renderHorizontalLine(GuiGraphicsExtractor context, int x, int y, int width, int color) {
        context.fill(x, y, x + width, y + 1, color);
    }

    private static void renderRectangle(GuiGraphicsExtractor context, int x, int y, int width, int height, int color) {
        context.fill(x, y, x + width, y + height, color);
    }

}
